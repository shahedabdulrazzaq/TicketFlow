package com.helpdesk.model;

import com.helpdesk.exceptions.InvalidStatusTransitionException;
import com.helpdesk.exceptions.InvalidTicketException;
import java.time.LocalDateTime;

public abstract class SupportTicket {
    private int id;
    private String title;
    private String description;
    private TicketStatus status;
    private TicketPriority priority;
    private LocalDateTime createdAt;
    private int createdBy; // id of the department user
    private Integer technicianId; // null = لسا ما انسند

    /** A new ticket: OPEN, created now, without a technician. */
    protected SupportTicket(int id, String title, String description, TicketPriority priority, int createdBy) {
        this(id, title, description, priority, createdBy, TicketStatus.OPEN, LocalDateTime.now(), null);
    }

    /** A ticket that is already saved in the database. */
    protected SupportTicket(int id, String title, String description, TicketPriority priority, int createdBy,
                            TicketStatus status, LocalDateTime createdAt, Integer technicianId) {
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidTicketException("Ticket title cannot be empty");
        }
        this.id = id;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.createdBy = createdBy;
        this.status = status;
        this.createdAt = createdAt;
        this.technicianId = technicianId;
    }

    public void changeStatus(TicketStatus next) {
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusTransitionException("Cannot move from " + status + " to " + next);
        }
        this.status = next;
    }

    public abstract String getTicketType();

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TicketStatus getStatus() { return status; }
    public TicketPriority getPriority() { return priority; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public int getCreatedBy() { return createdBy; }
    public Integer getTechnicianId() { return technicianId; }
    public void setTechnicianId(Integer technicianId) { this.technicianId = technicianId; }
}


