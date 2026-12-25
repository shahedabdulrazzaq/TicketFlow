package com.helpdesk.model;

public enum TicketStatus {
    OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED;

    public boolean canMoveTo(TicketStatus next) {
        switch (this) {
            case OPEN:        return next == ASSIGNED;
            case ASSIGNED:    return next == IN_PROGRESS;
            case IN_PROGRESS: return next == RESOLVED;
            case RESOLVED:    return next == CLOSED || next == IN_PROGRESS;
            default:          return false;
        }
    }
}
