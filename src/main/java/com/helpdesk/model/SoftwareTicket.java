package com.helpdesk.model;

public class SoftwareTicket extends SupportTicket {
    private static final long serialVersionUID = 1L;

    private String softwareName;
    private String version;

    public SoftwareTicket(int id, String title, String description, TicketPriority priority,
                          String softwareName, String version) {
        super(id, title, description, priority);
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

