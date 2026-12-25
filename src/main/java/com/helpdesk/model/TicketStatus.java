package com.helpdesk.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum TicketStatus {
    OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED;

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS;

    static {
        Map<TicketStatus, Set<TicketStatus>> map = new EnumMap<>(TicketStatus.class);
        map.put(OPEN, EnumSet.of(ASSIGNED));
        map.put(ASSIGNED, EnumSet.of(IN_PROGRESS));
        map.put(IN_PROGRESS, EnumSet.of(RESOLVED));
        map.put(RESOLVED, EnumSet.of(CLOSED, IN_PROGRESS));
        map.put(CLOSED, Collections.emptySet());
        ALLOWED_TRANSITIONS = Collections.unmodifiableMap(map);
    }

    public boolean canMoveTo(TicketStatus next) {
        if (next == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(this, Collections.emptySet()).contains(next);
    }
}
