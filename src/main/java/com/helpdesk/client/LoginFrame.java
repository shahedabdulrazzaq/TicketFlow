package com.helpdesk.client;

import com.helpdesk.protocol.Request;
import com.helpdesk.protocol.Response;
import com.helpdesk.protocol.Role;
import com.helpdesk.util.AppLogger;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** First window: connects to the server, logs in, and opens the window for the chosen role. */
public class LoginFrame extends JFrame {
    private static final Logger LOG = AppLogger.get(LoginFrame.class);

    private final JTextField hostField = new JTextField("localhost", 15);
    private final JTextField portField = new JTextField("5000");
    private final JTextField idField = new JTextField();
    private final JComboBox<Role> roleBox = new JComboBox<>(Role.values());
    private final JButton loginButton = new JButton("Log in");

    public LoginFrame() {
        super("TicketFlow - Log in");
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Your ID:"));
        form.add(idField);
        form.add(new JLabel("I am a:"));
        form.add(roleBox);
        form.add(new JLabel("Server:"));
        form.add(hostField);
        form.add(new JLabel("Port:"));
        form.add(portField);

        JPanel content = new JPanel(new BorderLayout(8, 16));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(form, BorderLayout.CENTER);
        content.add(loginButton, BorderLayout.SOUTH);
        setContentPane(content);

        loginButton.addActionListener(e -> login());
        getRootPane().setDefaultButton(loginButton); // Enter = Log in
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    private void login() {
        int id;
        int port;
        try {
            id = Integer.parseInt(idField.getText().trim());
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            showError("ID and port must be numbers.");
            return;
        }
        if (port < 1 || port > 65535) {
            showError("The port must be between 1 and 65535.");
            return;
        }
        String host = hostField.getText().trim();
        Role role = (Role) roleBox.getSelectedItem();
        loginButton.setEnabled(false);
        loginButton.setText("Connecting...");

        // Connecting may take seconds, so it runs in the background and the window does not freeze.
        new SwingWorker<Response, Void>() {
            private ClientConnection connection;

            @Override
            protected Response doInBackground() throws IOException {
                connection = new ClientConnection(host, port);
                return connection.send(Request.login(id, role));
            }

            @Override
            protected void done() { // back on the Swing thread
                loginButton.setEnabled(true);
                loginButton.setText("Log in");
                try {
                    Response response = get();
                    if (response.success()) {
                        openWindow(role, response.message(), connection);
                    } else {
                        connection.close();
                        showError(response.message());
                    }
                } catch (ExecutionException e) {
                    LOG.log(Level.WARNING, "Could not log in", e.getCause());
                    showError("Cannot reach the server. Is it running?");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void openWindow(Role role, String welcome, ClientConnection connection) {
        if (!isDisplayable()) { // the window was closed while we were connecting
            connection.close();
            return;
        }
        TicketFrame frame = role == Role.TECHNICIAN
                ? new TechnicianFrame(welcome, connection)
                : new UserFrame(welcome, connection);
        frame.start();
        dispose();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Log in", JOptionPane.ERROR_MESSAGE);
    }
}
