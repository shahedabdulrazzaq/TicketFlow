package com.helpdesk.model;

import java.time.LocalDateTime;

public class SoftwareTicket extends SupportTicket {
    private static final long serialVersionUID = 1L;

    private String softwareName;
    private String version;

    /** A new ticket. */
    public SoftwareTicket(int id, String title, String description, TicketPriority priority, int createdBy,
                          String softwareName, String version) {
        super(id, title, description, priority, createdBy);
        this.softwareName = softwareName;
        this.version = version;
    }

    /** A ticket that is already saved in the database. */
    public SoftwareTicket(int id, String title, String description, TicketPriority priority, int createdBy,
                          String softwareName, String version,
                          TicketStatus status, LocalDateTime createdAt, Integer technicianId) {
        super(id, title, description, priority, createdBy, status, createdAt, technicianId);
        this.softwareName = softwareName;
        this.version = version;
    }

    @Override
    public String getTicketType() {
        return "SOFTWARE";
    }

    public String getSoftwareName() { return softwareName; }
    public void setSoftwareName(String softwareName) { this.softwareName = softwareName; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
}

