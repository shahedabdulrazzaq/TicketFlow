package com.helpdesk.protocol;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Server to client. errorType is null on success, otherwise the exception name. */
public record Response(boolean success, String errorType, String message, ArrayList<TicketInfo> tickets)
        implements Serializable {

    public static Response ok(String message, List<TicketInfo> tickets) {
        return new Response(true, null, message, new ArrayList<>(tickets));
    }

    public static Response error(String errorType, String message) {
        return new Response(false, errorType, message, new ArrayList<>());
    }
}
