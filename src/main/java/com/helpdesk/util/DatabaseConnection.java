package com.helpdesk.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3308/campus_helpdesk";

    private static final String USER = "root";

    private static final String PASSWORD = "";

    private DatabaseConnection() {
        // Prevent creating objects from this utility class
    }

    public static Connection getConnection() throws SQLException {

        return DriverManager.getConnection(
                URL,
                USER,
                PASSWORD
        );
    }
}