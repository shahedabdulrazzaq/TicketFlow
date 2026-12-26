package com.helpdesk.model;

import com.helpdesk.exceptions.InvalidTicketException;
import java.time.LocalDateTime;

public abstract class SupportTicket {
    private int id;
    private String title;
    private String description;
    private TicketStatus status;
    private TicketPriority priority;
    private LocalDateTime createdAt;
    private Integer technicianId; // null = لسا ما انسند

    protected SupportTicket(int id, String title, String description, TicketPriority priority) {
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidTicketException("Ticket title cannot be empty");
        }
        this.id = id;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.status = TicketStatus.OPEN;
        this.createdAt = LocalDateTime.now();
    }

    public void changeStatus(TicketStatus next) {
        if (!status.canMoveTo(next)) {
            throw new InvalidTicketException("Cannot move from " + status + " to " + next);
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
    public Integer getTechnicianId() { return technicianId; }
    public void setTechnicianId(Integer technicianId) { this.technicianId = technicianId; }
}


