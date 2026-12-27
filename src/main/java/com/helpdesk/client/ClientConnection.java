package com.helpdesk.client;

import com.helpdesk.protocol.Request;
import com.helpdesk.protocol.Response;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/** The client's side of the TCP connection. Never call it from the Swing thread, because it waits. */
public class ClientConnection {
    private static final int TIMEOUT_MS = 10_000;

    private final Socket socket = new Socket();
    private final ObjectOutputStream out;
    private final ObjectInputStream in;

    public ClientConnection(String host, int port) throws IOException {
        try {
            socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS); // do not wait forever for an answer
            socket.setTcpNoDelay(true);
            // Same order as the server: output first, then flush, then input.
            out = new ObjectOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());
        } catch (IOException e) {
            close();
            throw e;
        }
    }

    /** Sends one request and waits for its response. synchronized: one conversation at a time. */
    public synchronized Response send(Request request) throws IOException {
        try {
            out.writeObject(request);
            out.reset();
            out.flush();
            return (Response) in.readObject();
        } catch (IOException e) {
            close(); // the stream may be broken in the middle, so it cannot be used again
            throw e;
        } catch (ClassNotFoundException e) {
            close();
            throw new IOException("The server uses a different version", e);
        }
    }

    /** Not synchronized, so it can also interrupt a send() that is waiting. */
    public void close() {
        try {
            socket.close();
        } catch (IOException e) {
            // Nothing to do: we are leaving anyway.
        }
    }
}
