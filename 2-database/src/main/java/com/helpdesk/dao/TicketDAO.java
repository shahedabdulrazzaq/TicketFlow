package com.helpdesk.dao;

import com.helpdesk.exceptions.TechnicianBusyException;
import com.helpdesk.exceptions.TicketAlreadyClaimedException;
import com.helpdesk.model.HardwareTicket;
import com.helpdesk.model.SoftwareTicket;
import com.helpdesk.model.SupportTicket;
import com.helpdesk.model.TicketPriority;
import com.helpdesk.model.TicketStatus;
import com.helpdesk.protocol.Role;
import com.helpdesk.server.TicketRepository;
import com.helpdesk.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves tickets in MySQL. Every change also writes a row in ticket_audit_logs,
 * and both are done in one transaction: either both are saved or neither is.
 */
public class TicketDAO implements TicketRepository {

    // Count open tickets
    public int countOpenTickets() throws SQLException {

        String sql =
                "SELECT COUNT(*) FROM support_tickets WHERE status = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, "OPEN");

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }

                return 0;
            }
        }
    }

    // Assign a ticket to a technician
    @Override
    public void claimTicket(int ticketId, int technicianId)
            throws SQLException,
            TechnicianBusyException,
            TicketAlreadyClaimedException {

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {

                // Step 1: Lock technician row
                String status;

                String lockSql =
                        "SELECT availability_status " +
                        "FROM it_technicians " +
                        "WHERE technician_id = ? FOR UPDATE";

                try (PreparedStatement ps = con.prepareStatement(lockSql)) {

                    ps.setInt(1, technicianId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "Unknown technician: " + technicianId
                            );
                        }

                        status = rs.getString("availability_status");
                    }
                }

                // Check technician availability
                if (!"AVAILABLE".equals(status)) {

                    throw new TechnicianBusyException(
                            "Technician " + technicianId +
                            " is not available. Current status: " + status
                    );
                }

                // Step 2: Count active tickets
                int active;

                String countSql =
                        "SELECT COUNT(*) FROM support_tickets " +
                        "WHERE technician_id = ? " +
                        "AND status IN ('ASSIGNED', 'IN_PROGRESS')";

                try (PreparedStatement ps = con.prepareStatement(countSql)) {

                    ps.setInt(1, technicianId);

                    try (ResultSet rs = ps.executeQuery()) {

                        rs.next();
                        active = rs.getInt(1);
                    }
                }

                // Check maximum active tickets
                if (active >= MAX_ACTIVE) {

                    throw new TechnicianBusyException(
                            "Technician " + technicianId +
                            " has reached the maximum active tickets"
                    );
                }

                // Step 3: Assign ticket only if it is still OPEN
                String updateSql =
                        "UPDATE support_tickets " +
                        "SET technician_id = ?, " +
                        "status = 'ASSIGNED', " +
                        "assigned_at = CURRENT_TIMESTAMP " +
                        "WHERE ticket_id = ? " +
                        "AND status = 'OPEN' " +
                        "AND technician_id IS NULL";

                int rowsAffected;

                try (PreparedStatement ps = con.prepareStatement(updateSql)) {

                    ps.setInt(1, technicianId);
                    ps.setInt(2, ticketId);

                    rowsAffected = ps.executeUpdate();
                }

                // Check whether ticket was successfully assigned
                if (rowsAffected == 0) {

                    throw new TicketAlreadyClaimedException(
                            "Ticket " + ticketId +
                            " is already assigned or unavailable"
                    );
                }

                // Step 4: Insert audit log
                addLog(con, ticketId, null, technicianId, "ASSIGNED",
                        TicketStatus.OPEN, TicketStatus.ASSIGNED, "Technician claimed the ticket");

                // Step 5: Commit transaction
                con.commit();

            } catch (SQLException |
                     TechnicianBusyException |
                     TicketAlreadyClaimedException e) {

                // Rollback if any step fails
                try {
                    con.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }
        }
    }

    // Read all tickets. The server calls it once when it starts
    @Override
    public List<SupportTicket> findAll() throws SQLException {

        String sql = "SELECT * FROM support_tickets ORDER BY ticket_id";
        List<SupportTicket> tickets = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                tickets.add(readTicket(rs));
            }
        }
        return tickets;
    }

    // Name of a user or technician, or null if the id does not exist
    @Override
    public String findName(int personId, Role role) throws SQLException {

        String sql = role == Role.TECHNICIAN
                ? "SELECT full_name FROM it_technicians WHERE technician_id = ?"
                : "SELECT full_name FROM department_users WHERE user_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, personId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("full_name") : null;
            }
        }
    }

    // Save a new ticket
    @Override
    public void insert(SupportTicket ticket) throws SQLException {

        String sql =
                "INSERT INTO support_tickets " +
                "(ticket_id, user_id, ticket_type, title, description, priority, " +
                "device_type, location, software_name, software_version, status, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        HardwareTicket hardware = ticket instanceof HardwareTicket h ? h : null;
        SoftwareTicket software = ticket instanceof SoftwareTicket s ? s : null;

        inTransaction(con -> {
            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, ticket.getId());
                ps.setInt(2, ticket.getCreatedBy());
                ps.setString(3, ticket.getTicketType());
                ps.setString(4, ticket.getTitle());
                ps.setString(5, ticket.getDescription());
                ps.setString(6, ticket.getPriority().name());
                ps.setString(7, hardware == null ? null : hardware.getAssetTag());
                ps.setString(8, hardware == null ? null : hardware.getLocation());
                ps.setString(9, software == null ? null : software.getSoftwareName());
                ps.setString(10, software == null ? null : software.getVersion());
                ps.setString(11, ticket.getStatus().name());
                ps.setObject(12, ticket.getCreatedAt());

                ps.executeUpdate();
            }
            addLog(con, ticket.getId(), ticket.getCreatedBy(), null, "CREATED",
                    null, ticket.getStatus(), "Ticket created");
        });
    }

    // Change the status of a ticket that already has a technician
    @Override
    public void updateStatus(int ticketId, TicketStatus newStatus) throws SQLException {

        // FOR UPDATE locks the row until commit, so the old status cannot change in between
        String selectSql =
                "SELECT status, technician_id FROM support_tickets " +
                "WHERE ticket_id = ? FOR UPDATE";
        String updateSql = "UPDATE support_tickets SET status = ? WHERE ticket_id = ?";

        inTransaction(con -> {
            TicketStatus oldStatus;
            int technicianId;

            try (PreparedStatement ps = con.prepareStatement(selectSql)) {
                ps.setInt(1, ticketId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Ticket " + ticketId + " is not in the database");
                    }
                    oldStatus = TicketStatus.valueOf(rs.getString("status"));
                    technicianId = rs.getInt("technician_id");
                }
            }

            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setString(1, newStatus.name());
                ps.setInt(2, ticketId);
                ps.executeUpdate();
            }
            addLog(con, ticketId, null, technicianId, "STATUS_CHANGED",
                    oldStatus, newStatus, "Technician changed the status");
        });
    }

    // Uses the caller's connection, so the log row belongs to the same transaction
    private void addLog(Connection con, int ticketId, Integer userId, Integer technicianId, String action,
                        TicketStatus oldStatus, TicketStatus newStatus, String description) throws SQLException {

        String sql =
                "INSERT INTO ticket_audit_logs " +
                "(ticket_id, actor_user_id, actor_technician_id, action_type, " +
                "old_status, new_status, description) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            ps.setObject(2, userId, Types.INTEGER);
            ps.setObject(3, technicianId, Types.INTEGER);
            ps.setString(4, action);
            ps.setString(5, oldStatus == null ? null : oldStatus.name());
            ps.setString(6, newStatus.name());
            ps.setString(7, description);
            ps.executeUpdate();
        }
    }

    private interface Work {
        void run(Connection con) throws SQLException;
    }

    // Runs the work, then commits. If anything fails, everything is rolled back
    private void inTransaction(Work work) throws SQLException {

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                work.run(con);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    // Turns one table row into a HardwareTicket or a SoftwareTicket
    private SupportTicket readTicket(ResultSet rs) throws SQLException {

        int id = rs.getInt("ticket_id");
        String title = rs.getString("title");
        String description = rs.getString("description");
        TicketPriority priority = TicketPriority.valueOf(rs.getString("priority"));
        int createdBy = rs.getInt("user_id");
        TicketStatus status = TicketStatus.valueOf(rs.getString("status"));
        LocalDateTime createdAt = rs.getObject("created_at", LocalDateTime.class);
        Integer technicianId = rs.getObject("technician_id", Integer.class);

        if (rs.getString("ticket_type").equals("HARDWARE")) {
            return new HardwareTicket(id, title, description, priority, createdBy,
                    rs.getString("device_type"), rs.getString("location"), status, createdAt, technicianId);
        }
        return new SoftwareTicket(id, title, description, priority, createdBy,
                rs.getString("software_name"), rs.getString("software_version"), status, createdAt, technicianId);
    }
}
