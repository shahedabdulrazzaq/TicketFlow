package com.helpdesk.protocol;

import com.helpdesk.model.TicketPriority;
import com.helpdesk.model.TicketStatus;

import java.io.Serializable;

/** Client to server. Fields a command does not need stay null (or 0). */
public record Request(Command command, int userId, Role role, int ticketId, TicketStatus newStatus,
                      Category category, String title, String description, TicketPriority priority,
                      String item, String itemInfo) implements Serializable {

    /** userId = the person's id in the database: a department user or a technician. */
    public static Request login(int userId, Role role) {
        return new Request(Command.LOGIN, userId, role, 0, null, null, null, null, null, null, null);
    }

    /**
     * HARDWARE: item = device or asset tag, itemInfo = location.
     * SOFTWARE: item = software name, itemInfo = version.
     */
    public static Request createTicket(Category category, String title, String description,
                                       TicketPriority priority, String item, String itemInfo) {
        return new Request(Command.CREATE_TICKET, 0, null, 0, null,
                category, title, description, priority, item, itemInfo);
    }

    public static Request claimTicket(int ticketId) {
        return new Request(Command.CLAIM_TICKET, 0, null, ticketId, null, null, null, null, null, null, null);
    }

    public static Request updateStatus(int ticketId, TicketStatus newStatus) {
        return new Request(Command.UPDATE_STATUS, 0, null, ticketId, newStatus, null, null, null, null, null, null);
    }

    /** For LIST_OPEN, MY_TICKETS, CLAIM_NEXT and LOGOUT. */
    public static Request of(Command command) {
        return new Request(command, 0, null, 0, null, null, null, null, null, null, null);
    }
}
