package com.helpdesk.client;

import com.helpdesk.protocol.Request;
import com.helpdesk.protocol.Response;
import com.helpdesk.util.AppLogger;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** What the user window and the technician window have in common. All methods run on the Swing thread. */
abstract class TicketFrame extends JFrame {
    private static final Logger LOG = AppLogger.get(TicketFrame.class);
    private static final int REFRESH_MS = 5_000;

    private final ClientConnection connection;
    private final JLabel statusLabel = new JLabel(" ");
    private final Timer refreshTimer = new Timer(REFRESH_MS, e -> autoRefresh());
    private int waitingRequests; // sent but not answered yet
    private int waitingActions;  // only those the person started with a button
    private boolean closed;

    TicketFrame(String title, String welcome, ClientConnection connection) {
        super("TicketFlow - " + title);
        this.connection = connection;

        JButton logoutButton = new JButton("Log out");
        logoutButton.addActionListener(e -> backToLogin());
        JPanel top = new JPanel(new BorderLayout());
        top.add(new JLabel(welcome), BorderLayout.CENTER);
        top.add(logoutButton, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(top, BorderLayout.NORTH);
        content.add(statusLabel, BorderLayout.SOUTH);
        setContentPane(content);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                disconnect();
            }
        });
    }

    /** Asks the server for the current tickets. */
    abstract void refresh();

    /** Enables only the buttons that make sense now. */
    abstract void updateButtons();

    void start() {
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        updateButtons();
        refresh();
        refreshTimer.start(); // the server does not push news, so we ask regularly
    }

    boolean isBusy() {
        return waitingActions > 0;
    }

    void showStatus(String message) {
        statusLabel.setText(message);
    }

    /** For buttons: shows errors in a dialog and refreshes the tables afterwards. */
    void sendAction(Request request, Consumer<Response> onSuccess) {
        send(request, onSuccess, true);
    }

    /** For loading tables: errors appear only in the status line. */
    void sendQuietly(Request request, Consumer<Response> onSuccess) {
        send(request, onSuccess, false);
    }

    /** Talks to the server in the background, then handles the answer on the Swing thread. */
    private void send(Request request, Consumer<Response> onSuccess, boolean action) {
        waitingRequests++;
        if (action) {
            waitingActions++;
            updateButtons();
        }
        new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                return connection.send(request);
            }

            @Override
            protected void done() {
                waitingRequests--;
                if (action) {
                    waitingActions--;
                }
                if (closed) {
                    return;
                }
                try {
                    Response response = get();
                    if (response.success()) {
                        onSuccess.accept(response);
                    } else if (action) {
                        showError(response.message());
                    } else {
                        showStatus(response.message());
                    }
                } catch (ExecutionException e) {
                    LOG.log(Level.WARNING, "Connection lost", e.getCause());
                    disconnect();
                    showError("The connection to the server was lost. Please log in again.");
                    backToLogin();
                    return;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                updateButtons();
                if (action && !closed) {
                    refresh();
                }
            }
        }.execute();
    }

    private void autoRefresh() {
        if (waitingRequests == 0) { // a slow server must not collect a pile of requests
            refresh();
        }
    }

    private void backToLogin() {
        disconnect();
        dispose();
        new LoginFrame().setVisible(true);
    }

    private void disconnect() {
        closed = true;
        refreshTimer.stop();
        connection.close();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "TicketFlow", JOptionPane.ERROR_MESSAGE);
    }
}
