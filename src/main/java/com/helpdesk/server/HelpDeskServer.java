package com.helpdesk.server;

import com.helpdesk.dao.TicketDAO;
import com.helpdesk.util.AppLogger;
import com.helpdesk.util.DatabaseConnection;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * T03 Campus IT Help Desk: multithreaded TCP server.
 * Accepts clients and gives each one a thread from the pool.
 */
public class HelpDeskServer {

    private static final Logger LOG = AppLogger.get(HelpDeskServer.class);
    private static final int DEFAULT_PORT = 5000;
    /** Each client uses one thread; client number 101 waits until someone leaves. */
    private static final int MAX_CLIENTS = 100;

    private final ServerSocket serverSocket;
    private final TicketManager manager;
    private final ExecutorService pool = Executors.newFixedThreadPool(MAX_CLIENTS);
    private final Set<Socket> openSockets = ConcurrentHashMap.newKeySet();

    public HelpDeskServer(int port, TicketManager manager) throws IOException {
        this.serverSocket = new ServerSocket(port);
        this.manager = manager;
    }

    public int getPort() { return serverSocket.getLocalPort(); }

    /** Accept loop. Runs until stop() is called. */
    public void start() {
        LOG.info("Server is listening on port " + getPort());
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept(); // waits here for the next client
                openSockets.add(socket);
                pool.execute(() -> {
                    try {
                        new ClientHandler(socket, manager).run();
                    } finally {
                        openSockets.remove(socket);
                    }
                });
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    LOG.log(Level.WARNING, "Could not accept a client", e);
                }
            }
        }
    }

    public void stop() throws IOException {
        serverSocket.close();  // ends accept()
        pool.shutdown();       // no new clients
        for (Socket s : openSockets) {
            s.close();         // ends readObject() in its handler
        }
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        TicketRepository repository;
        if (DatabaseConnection.isConfigured()) {
            repository = new TicketDAO();
        } else {
            LOG.warning("db.properties was not found: tickets will NOT be saved after the server stops");
            repository = new TicketRepository() { };
        }
        new HelpDeskServer(port, new TicketManager(repository)).start();
    }
}
