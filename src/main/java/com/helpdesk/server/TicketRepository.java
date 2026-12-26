package com.helpdesk.server;

import com.helpdesk.exceptions.TechnicianBusyException;
import com.helpdesk.exceptions.TicketAlreadyClaimedException;
import com.helpdesk.model.SupportTicket;
import com.helpdesk.model.TicketStatus;
import com.helpdesk.protocol.Role;

import java.sql.SQLException;
import java.util.List;

/**
 * What the server needs from the database. TicketDAO implements it.
 * The empty default methods let the server run without a database (nothing is saved).
 * Many threads call it at once, so each call must use its own Connection.
 */
public interface TicketRepository {
    /** A technician with this many active tickets is busy. */
    int MAX_ACTIVE = 3;

    default List<SupportTicket> findAll() throws SQLException { return List.of(); }
    /** The person's name, or null if this id does not exist. */
    default String findName(int userId, Role role) throws SQLException { return "#" + userId; }

    default void insert(SupportTicket ticket) throws SQLException { }
    /** Saves the technician and status ASSIGNED. */
    default void claimTicket(int ticketId, int technicianId)
            throws SQLException, TechnicianBusyException, TicketAlreadyClaimedException { }

    default void updateStatus(int ticketId, TicketStatus newStatus) throws SQLException { }
}
