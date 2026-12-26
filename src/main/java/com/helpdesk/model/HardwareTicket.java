package com.helpdesk.model;

public class HardwareTicket extends SupportTicket {
    private static final long serialVersionUID = 1L;

    private String assetTag;
    private String location;

    public HardwareTicket(int id, String title, String description, TicketPriority priority,
                          String assetTag, String location) {
        super(id, title, description, priority);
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
