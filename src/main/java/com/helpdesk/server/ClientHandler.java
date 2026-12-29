package com.helpdesk.server;

import com.helpdesk.exceptions.InvalidStatusTransitionException;
import com.helpdesk.exceptions.InvalidTicketException;
import com.helpdesk.exceptions.TechnicianBusyException;
import com.helpdesk.exceptions.TicketAlreadyClaimedException;
import com.helpdesk.protocol.Command;
import com.helpdesk.protocol.Request;
import com.helpdesk.protocol.Response;
import com.helpdesk.protocol.Role;
import com.helpdesk.protocol.TicketInfo;
import com.helpdesk.util.AppLogger;

import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.helpdesk.server.TicketManager.require;

/** Serves one client on its own thread: read a Request, do it, send a Response, repeat. */
class ClientHandler implements Runnable {
    private static final Logger LOG = AppLogger.get(ClientHandler.class);
    private static final int LOGIN_TIMEOUT_MS = 30_000;

    /** Accept only our own message classes, so a client cannot send dangerous objects. */
    private static final ObjectInputFilter FILTER = ObjectInputFilter.Config.createFilter(
            "com.helpdesk.protocol.*;com.helpdesk.model.*;"
                    + "java.lang.Enum;java.lang.Record;maxdepth=5;!*");

    private final Socket socket;
    private final TicketManager manager;
    // Set by LOGIN. Used by this thread only, so no synchronization is needed.
    private Integer userId; // null until login
    private Role role;

    ClientHandler(Socket socket, TicketManager manager) {
        this.socket = socket;
        this.manager = manager;
    }

    @Override
    public void run() {
        LOG.info("Connected: " + socket.getRemoteSocketAddress());
        try (socket) {
            socket.setTcpNoDelay(true);            // send small messages at once
            socket.setSoTimeout(LOGIN_TIMEOUT_MS); // a silent client must not hold a thread

            // Output first, then flush: the other side's ObjectInputStream waits for this header.
            ObjectOutputStream out = new ObjectOutputStream(
                    new BufferedOutputStream(socket.getOutputStream()));
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            in.setObjectInputFilter(FILTER);

            Request request;
            while ((request = (Request) in.readObject()) != null) {
                out.writeObject(handle(request));
                out.reset(); // forget sent objects, otherwise they stay in memory
                out.flush();
                if (userId != null) {
                    socket.setSoTimeout(0); // logged in: may stay idle
                }
                if (request.command() == Command.LOGOUT) {
                    break;
                }
            }
        } catch (EOFException e) {
            LOG.info("Client closed the connection: user " + userId);
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            // Only this client is affected. The server and the other clients continue.
            LOG.warning("Connection lost: user " + userId + " (" + e + ")");
        }
    }

    /** Turns every problem into an error Response, so the connection stays open. */
    private Response handle(Request request) {
        try {
            return execute(request);
        } catch (TicketAlreadyClaimedException | TechnicianBusyException
                 | InvalidTicketException | InvalidStatusTransitionException | IllegalArgumentException e) {
            LOG.info("Rejected " + request.command() + " from user " + userId + ": " + e.getMessage());
            return Response.error(e.getClass().getSimpleName(), e.getMessage());
        } catch (Exception e) {
            // Details go to the log only, not to the client.
            LOG.log(Level.SEVERE, "Failed " + request.command() + " from user " + userId, e);
            return Response.error("ServerError", "Internal server error, please try again");
        }
    }

    private Response execute(Request r) throws Exception {
        require(r.command() != null, "Missing command");
        require(userId != null || r.command() == Command.LOGIN || r.command() == Command.LOGOUT,
                "Please log in first");
        return switch (r.command()) {
            case LOGIN -> login(r);
            case CREATE_TICKET -> Response.ok("Ticket created", List.of(manager.createTicket(
                    r.category(), r.title(), r.description(), r.priority(), r.item(), r.itemInfo(), userId)));
            case LIST_OPEN -> Response.ok("Open tickets", manager.listOpen());
            case MY_TICKETS -> Response.ok("Your tickets",
                    manager.listFor(userId, role == Role.TECHNICIAN));
            case CLAIM_TICKET -> {
                requireTechnician();
                yield Response.ok("Ticket claimed", List.of(manager.claimTicket(r.ticketId(), userId)));
            }
            case CLAIM_NEXT -> {
                requireTechnician();
                TicketInfo next = manager.claimNext(userId);
                yield next == null ? Response.ok("No tickets are waiting", List.of())
                        : Response.ok("Ticket claimed", List.of(next));
            }
            case UPDATE_STATUS -> {
                requireTechnician();
                yield Response.ok("Status updated",
                        List.of(manager.updateStatus(r.ticketId(), r.newStatus(), userId)));
            }
            case LOGOUT -> Response.ok("Goodbye", List.of());
        };
    }

    /** Checks that the id exists. The project does not ask for passwords. */
    private Response login(Request r) throws SQLException {
        require(userId == null, "Already logged in");
        require(r.userId() > 0 && r.role() != null, "User id and role are required");
        String name = manager.findName(r.userId(), r.role());
        require(name != null, "There is no " + r.role() + " with id " + r.userId());
        userId = r.userId();
        role = r.role();
        return Response.ok("Welcome " + name, List.of());
    }

    private void requireTechnician() {
        require(role == Role.TECHNICIAN, "Only technicians can do this");
    }
}
