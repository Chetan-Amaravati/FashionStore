package com.fashionstore.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    // Database configuration
    private static final String URL = "jdbc:mysql://localhost:3306/fashion_store?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";        // change if needed
    private static final String PASSWORD = "root";    // change if needed

    // Static block to load driver (good practice)
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("MySQL Driver Loaded Successfully");
        } catch (ClassNotFoundException e) {
            System.out.println("Failed to load MySQL Driver");
            e.printStackTrace();
        }
    }

    // Method to get connection
    public static Connection getConnection() {
        Connection connection = null;

        try {
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Database Connected Successfully 🚀");
        } catch (SQLException e) {
            System.out.println("Database Connection Failed ❌");
            e.printStackTrace();
        }

        return connection;
    }

    // Method to close connection (very important)
    public static void closeConnection(Connection connection) {
        try {
            if (connection != null) {
                connection.close();
                System.out.println("Connection Closed");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}