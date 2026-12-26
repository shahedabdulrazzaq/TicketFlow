package com.helpdesk.dao;

import com.helpdesk.util.DatabaseConnection;
import com.helpdesk.exceptions.TechnicianBusyException;
import com.helpdesk.exceptions.TicketAlreadyClaimedException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TicketDAO {

    private static final int MAX_ACTIVE = 3;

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
String logSql =
        "INSERT INTO ticket_audit_logs " +
        "(ticket_id, actor_technician_id, action_type, " +
        "old_status, new_status, description) " +
        "VALUES (?, ?, ?, ?, ?, ?)";

try (PreparedStatement ps = con.prepareStatement(logSql)) {

    ps.setInt(1, ticketId);
    ps.setInt(2, technicianId);
    ps.setString(3, "ASSIGNED");
    ps.setString(4, "OPEN");
    ps.setString(5, "ASSIGNED");
    ps.setString(6, "Technician claimed the ticket");

    ps.executeUpdate();
}

// Step 5: Commit transaction
con.commit(); 

System.out.println(
        "SUCCESS: Technician " + technicianId +
        " claimed ticket " + ticketId
);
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
}
