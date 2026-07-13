package com.exam.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {

    private static final String DB_URL;
    private static final String DB_USER;
    private static final String DB_PASSWORD;

    static {
        Properties props = new Properties();
        try (InputStream is = DatabaseConnection.class
                .getResourceAsStream("/database.properties")) {
            if (is != null) {
                props.load(is);
            } else {
                System.err.println("[DatabaseConnection] database.properties not found on classpath " +
                        "— falling back to built-in defaults.");
            }
        } catch (IOException e) {
            System.err.println("[DatabaseConnection] Could not read database.properties: "
                    + e.getMessage() + " — using defaults.");
        }

        String host = props.getProperty("db.host", "127.0.0.1");
        String port = props.getProperty("db.port", "3306");
        String name = props.getProperty("db.name", "online_exam_db");
        DB_USER     = props.getProperty("db.user", "root");
        DB_PASSWORD = props.getProperty("db.password", "");

        DB_URL = "jdbc:mysql://" + host + ":" + port + "/" + name
               + "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    }

    private DatabaseConnection() {}

    public static Connection getConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            throw new RuntimeException(
                    "MySQL JDBC driver not found. "
                    + "Ensure mysql-connector-j is declared in pom.xml.", e);
        } catch (SQLException e) {
            System.err.println("=== DATABASE CONNECTION FAILED ===");
            System.err.println("JDBC URL  : " + DB_URL);
            System.err.println("SQLState  : " + e.getSQLState());
            System.err.println("ErrorCode : " + e.getErrorCode());
            System.err.println("Message   : " + e.getMessage());
            System.err.println();
            System.err.println("Diagnose:");
            System.err.println("  08S01 → TCP refused. MySQL not listening on this host/port.");
            System.err.println("  08001 → MySQL is not running.");
            System.err.println("  28000 → Wrong username or password.");
            System.err.println("  42000 → Database does not exist. Run database.sql.");
            System.err.println();
            System.err.println("Tip: edit src/main/resources/database.properties to change connection settings.");
            e.printStackTrace();
            throw new RuntimeException(
                    "Cannot connect to database at " + DB_URL + " — " + e.getMessage(), e);
        }
    }

    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                System.err.println("Warning: failed to close connection — " + e.getMessage());
            }
        }
    }
}
