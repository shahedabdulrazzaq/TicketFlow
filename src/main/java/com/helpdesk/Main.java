package com.helpdesk;

import com.helpdesk.util.AppLogger;
import java.util.logging.Logger;

public class Main {
    private static final Logger LOG = AppLogger.get(Main.class);

    public static void main(String[] args) {
        LOG.info("TicketFlow started");
    }
}