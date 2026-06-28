package com.pms.database;

import java.sql.*;

/**
 * This class connects our Java program to MySQL database
 * Think of it as a telephone line to our database
 */
public class DatabaseConnection {

    // We only want ONE connection (like having one telephone line)
    private static DatabaseConnection instance;
    private Connection connection;

    // Database details - like phone number and address
    private static final String URL = "jdbc:mysql://localhost:3306/";
    private static final String DATABASE_NAME = "parking_system";
    private static final String USERNAME = "root";  // Your MySQL username
    private static final String PASSWORD = "root";      // Your MySQL password (empty if none)

    /**
     * Private constructor - only we can create this
     */
    private DatabaseConnection() {
        try {
            // Step 1: Load the MySQL driver (like inserting SIM card)
            Class.forName("com.mysql.cj.jdbc.Driver");

            // Step 2: Create the database if it doesn't exist
            createDatabaseIfNotExists();

            // Step 3: Connect to the database
            connect();

            System.out.println("✅ Database connection successful!");

        } catch (ClassNotFoundException e) {
            System.out.println("❌ MySQL Driver not found! Did you add mysql-connector.jar?");
            e.printStackTrace();
        }
    }

    /**
     * Create the database if it doesn't exist
     */
    private void createDatabaseIfNotExists() {
        try {
            // Connect without database name first
            Connection tempConn = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            Statement stmt = tempConn.createStatement();

            // Create database
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DATABASE_NAME);
            System.out.println("✅ Database '" + DATABASE_NAME + "' is ready");

            tempConn.close();
        } catch (SQLException e) {
            System.out.println("❌ Failed to create database");
            e.printStackTrace();
        }
    }

    /**
     * Actually connect to the database
     */
    private void connect() {
        try {
            // Connect to the specific database
            connection = DriverManager.getConnection(URL + DATABASE_NAME, USERNAME, PASSWORD);
            System.out.println("📞 Connected to database: " + DATABASE_NAME);
        } catch (SQLException e) {
            System.out.println("❌ Cannot connect to database! Check if MySQL is running");
            e.printStackTrace();
        }
    }

    /**
     * Get the one and only connection instance
     */
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Get the connection (for other classes to use)
     */
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connect();
        }
        return connection;
    }

    /**
     * Test if connection works
     */
    public boolean testConnection() {
        try {
            Connection conn = getConnection();
            Statement stmt = conn.createStatement();
            stmt.executeQuery("SELECT 1");
            System.out.println("✅ Connection test passed!");
            return true;
        } catch (SQLException e) {
            System.out.println("❌ Connection test failed!");
            return false;
        }
    }

    /**
     * Close connection when done
     */
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("🔌 Database connection closed");
            }
        } catch (SQLException e) {
            System.out.println("Error closing connection");
        }
    }
}