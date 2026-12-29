package com.helpdesk;

import com.helpdesk.client.ClientApp;
import com.helpdesk.server.HelpDeskServer;
import com.helpdesk.util.AppLogger;
import java.util.Arrays;
import java.util.logging.Logger;

/**
 * Starting point of the program.
 * No arguments: opens the client window.
 * "server" or "server 6000": starts the server on port 5000 or on the given port.
 */
public class Main {
    private static final Logger LOG = AppLogger.get(Main.class);

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            LOG.info("TicketFlow client started");
            ClientApp.main(args);
        } else if (args[0].equalsIgnoreCase("server")) {
            LOG.info("TicketFlow server started");
            HelpDeskServer.main(Arrays.copyOfRange(args, 1, args.length)); // the rest: the port, if given
        } else {
            System.err.println("Unknown option: " + args[0] + ". Use no option (client) or: server [port]");
        }
    }
}
