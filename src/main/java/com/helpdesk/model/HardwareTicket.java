package com.helpdesk.model;

import java.time.LocalDateTime;

public class HardwareTicket extends SupportTicket {
    private static final long serialVersionUID = 1L;

    private String assetTag;
    private String location;

    /** A new ticket. */
    public HardwareTicket(int id, String title, String description, TicketPriority priority, int createdBy,
                          String assetTag, String location) {
        super(id, title, description, priority, createdBy);
        this.assetTag = assetTag;
        this.location = location;
    }

    /** A ticket that is already saved in the database. */
    public HardwareTicket(int id, String title, String description, TicketPriority priority, int createdBy,
                          String assetTag, String location,
                          TicketStatus status, LocalDateTime createdAt, Integer technicianId) {
        super(id, title, description, priority, createdBy, status, createdAt, technicianId);
        this.assetTag = assetTag;
        this.location = location;
    }

    @Override
    public String getTicketType() {
        return "HARDWARE";
    }

    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
}
