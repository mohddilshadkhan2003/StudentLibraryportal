package com.library;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBUtil {
    private DBUtil() {}

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("The MySQL JDBC driver is not available.", exception);
        }
        String url = requiredEnv("LIB_DB_URL");
        String user = requiredEnv("LIB_DB_USER");
        String password = requiredEnv("LIB_DB_PASSWORD");
        return DriverManager.getConnection(url, user, password);
    }

    private static String requiredEnv(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Required database setting is missing: " + name);
        }
        return value;
    }
}
