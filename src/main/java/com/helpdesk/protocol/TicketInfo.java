package com.helpdesk.protocol;

import com.helpdesk.model.HardwareTicket;
import com.helpdesk.model.SoftwareTicket;
import com.helpdesk.model.SupportTicket;
import com.helpdesk.model.TicketPriority;
import com.helpdesk.model.TicketStatus;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Read-only copy of a ticket that is safe to send while other threads change the original.
 * item and itemInfo have the same meaning as in Request.createTicket.
 * technicianId is null while nobody has claimed the ticket.
 */
public record TicketInfo(int id, Category category, String title, String description, TicketPriority priority,
                         String item, String itemInfo, int createdBy, LocalDateTime createdAt,
                         TicketStatus status, Integer technicianId)
        implements Serializable {

    public static TicketInfo from(SupportTicket t) {
        synchronized (t) { // status and technician must belong to the same moment
            String item = null;
            String itemInfo = null;
            if (t instanceof HardwareTicket h) {
                item = h.getAssetTag();
                itemInfo = h.getLocation();
            } else if (t instanceof SoftwareTicket s) {
                item = s.getSoftwareName();
                itemInfo = s.getVersion();
            }
            return new TicketInfo(t.getId(), Category.valueOf(t.getTicketType()),
                    t.getTitle(), t.getDescription(), t.getPriority(),
                    item, itemInfo, t.getCreatedBy(), t.getCreatedAt(), t.getStatus(), t.getTechnicianId());
        }
    }
}
