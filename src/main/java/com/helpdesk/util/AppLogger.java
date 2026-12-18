package com.helpdesk.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class AppLogger {
    private static boolean configured = false;

    private AppLogger() {}

    public static synchronized Logger get(Class<?> cls) {
        if (!configured) {
            try {
                Files.createDirectories(Paths.get("logs"));
                FileHandler fh = new FileHandler("logs/app.log", true);
                fh.setFormatter(new SimpleFormatter());
                Logger.getLogger("").addHandler(fh);
            } catch (IOException e) {
                System.err.println("Logging setup failed: " + e.getMessage());
            }
            configured = true;
        }
        return Logger.getLogger(cls.getName());
    }
}