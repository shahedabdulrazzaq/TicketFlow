package com.helpdesk.client;

import com.helpdesk.util.AppLogger;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.logging.Level;

/** Starts the desktop client. Run it once for every user you want to simulate. */
public class ClientApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                AppLogger.get(ClientApp.class).log(Level.WARNING, "Using the default look and feel", e);
            }
            new LoginFrame().setVisible(true);
        });
    }
}
