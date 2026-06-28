package com.pms.launcher;

import com.pms.database.DatabaseConnection;
import com.pms.views.LoginFrame;

import javax.swing.*;

/**
 * Main entry point for the Parking Manager application
 * This is the ONLY file you should run!
 */
public class Main {
    public static void main(String[] args) {
        // Show startup message
        System.out.println("🚗 Parking Manager Starting...");
        System.out.println("================================");

        // Set system look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            System.out.println("✅ Look and feel set");
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Test database connection
        try {
            DatabaseConnection.getInstance().testConnection();
            System.out.println("✅ Database connected");
        } catch (Exception e) {
            System.out.println("❌ Database connection failed: " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                    "Cannot connect to database!\nPlease check if MySQL is running.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        // Start login screen
        SwingUtilities.invokeLater(() -> {
            System.out.println("✅ Opening login screen");
            new LoginFrame().setVisible(true);
        });

        System.out.println("================================");
    }
}