package com.pms.views;

import com.pms.components.ModernButton;
import com.pms.components.ModernTextField;
import com.pms.database.DatabaseConnection;
import com.pms.models.User;
import com.pms.utils.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DashboardFrame extends JFrame {

    private User currentUser;
    private JPanel parkingGridPanel;
    private JLabel statsLabel;
    private JLabel timeLabel;
    private String currentFloor = "B1";
    private Timer clockTimer;

    private static final Color AVAILABLE_COLOR = Constants.SUCCESS_GREEN;
    private static final Color OCCUPIED_COLOR = Constants.ERROR_RED;

    public DashboardFrame(User user) {
        this.currentUser = user;
        initializeUI();
        startClock();
        loadParkingSpots();
    }

    private void initializeUI() {
        setTitle("Parking Manager");
        setSize(Constants.WINDOW_WIDTH, Constants.WINDOW_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(1200, 700));

        // Main layout with outer padding
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Constants.BACKGROUND_LIGHT);
        mainPanel.setBorder(new EmptyBorder(Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER));

        // Create left sidebar
        mainPanel.add(createSidebar(), BorderLayout.WEST);

        // Create right container
        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(Constants.BACKGROUND_LIGHT);
        rightContainer.setBorder(new EmptyBorder(0, Constants.SPACING_SECTION, 0, 0));

        // Add top bar
        rightContainer.add(createTopBar(), BorderLayout.NORTH);

        // Add main content
        rightContainer.add(createMainContent(), BorderLayout.CENTER);

        mainPanel.add(rightContainer, BorderLayout.CENTER);
        add(mainPanel);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(Constants.SIDEBAR_WIDTH, getHeight()));
        sidebar.setBackground(Constants.SIDEBAR_GRAY);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Constants.BORDER_GRAY));

        // ===== USER PROFILE =====
        JPanel profilePanel = new JPanel();
        profilePanel.setLayout(new BoxLayout(profilePanel, BoxLayout.Y_AXIS));
        profilePanel.setOpaque(false);
        profilePanel.setBorder(new EmptyBorder(Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD));

        // Avatar
        JPanel avatarPanel = createAvatar();
        avatarPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        profilePanel.add(avatarPanel);

        profilePanel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        // User name
        JLabel nameLabel = new JLabel(currentUser.getFullName());
        nameLabel.setFont(Constants.FONT_SECTION_TITLE);
        nameLabel.setForeground(Constants.TEXT_DARK);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        profilePanel.add(nameLabel);

        // User email
        JLabel emailLabel = new JLabel(currentUser.getEmail());
        emailLabel.setFont(Constants.FONT_SMALL);
        emailLabel.setForeground(Constants.TEXT_GRAY);
        emailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        profilePanel.add(emailLabel);

        // Role badge
        JLabel roleLabel = new JLabel(currentUser.getRole().toString());
        roleLabel.setFont(Constants.FONT_SMALL);
        roleLabel.setForeground(Constants.PRIMARY_BLUE);
        roleLabel.setBackground(new Color(64, 128, 255, 20));
        roleLabel.setOpaque(true);
        roleLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        roleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        profilePanel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));
        profilePanel.add(roleLabel);

        sidebar.add(profilePanel);
        sidebar.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== MENU ITEMS =====
        String[][] menuItems = {
                {"", "Dashboard", "dashboard"},
                {"", "Booking", "booking"},
                {"", "Parking spaces", "parking"},
                {"", "Reports", "reports"},
                {"️", "Problems", "problems"},
                {"", "Roles", "roles"},
                {"", "Settings", "settings"}
        };

        for (String[] item : menuItems) {
            JPanel menuItem = createMenuItem(item[0], item[1]);
            menuItem.setName(item[2]);
            sidebar.add(menuItem);
            sidebar.add(Box.createVerticalStrut(Constants.SPACING_MENU_ITEMS));
        }

        sidebar.add(Box.createVerticalGlue());

        // ===== LOGOUT BUTTON =====
        JPanel logoutPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        logoutPanel.setOpaque(false);
        logoutPanel.setBorder(new EmptyBorder(0, 0, 30, 0));

        ModernButton logoutBtn = new ModernButton("Logout");
        logoutBtn.setBackgroundColor(Constants.TEXT_GRAY);
        logoutBtn.addActionListener(e -> logout());
        logoutPanel.add(logoutBtn);

        sidebar.add(logoutPanel);

        return sidebar;
    }

    private JPanel createAvatar() {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Constants.PRIMARY_BLUE);
                g2.fillOval(0, 0, 60, 60);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Inter", Font.BOLD, 24));
                FontMetrics fm = g2.getFontMetrics();
                String firstChar = currentUser.getFullName().substring(0, 1);
                int x = (60 - fm.stringWidth(firstChar)) / 2;
                int y = (60 + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(firstChar, x, y);
            }
        };
    }

    private JPanel createMenuItem(String icon, String text) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        panel.setMaximumSize(new Dimension(Constants.SIDEBAR_WIDTH, 40));
        panel.setOpaque(false);
        panel.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        iconLabel.setPreferredSize(new Dimension(30, 20));
        panel.add(iconLabel);

        JLabel textLabel = new JLabel(text);
        textLabel.setFont(Constants.FONT_VALUE);
        textLabel.setForeground(Constants.TEXT_DARK);
        panel.add(textLabel);

        panel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                panel.setBackground(new Color(0, 0, 0, 5));
                panel.setOpaque(true);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                panel.setOpaque(false);
            }

            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                handleMenuClick(panel.getName());
            }
        });

        return panel;
    }

    private void handleMenuClick(String menuItem) {
        switch (menuItem) {
            case "dashboard":
                loadParkingSpots();
                showInfoDialog("Dashboard refreshed", "info");
                break;

            case "booking":
                openBooking();
                break;

            case "parking":
                showParkingSpaces();
                break;

            case "reports":
                openReports();
                break;

            case "problems":
                openProblems();
                break;

            case "roles":
                openStaffManagement();
                break;

            case "settings":
                openSettings();
                break;

            default:
                showInfoDialog("Feature coming soon: " + menuItem, "info");
                break;
        }
    }
    private void openBooking() {
        try {
            BookingFrame bookingFrame = new BookingFrame(currentUser);
            bookingFrame.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
            showInfoDialog("Error opening booking system: " + e.getMessage(), "error");
        }
    }

    private void openReports() {
        try {
            ReportsFrame reportsFrame = new ReportsFrame(currentUser);
            reportsFrame.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
            showInfoDialog("Error opening reports: " + e.getMessage(), "error");
        }
    }

    private void openProblems() {
        try {
            ProblemsFrame problemsFrame = new ProblemsFrame(currentUser);
            problemsFrame.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
            showInfoDialog("Error opening problems module: " + e.getMessage(), "error");
        }
    }

    private void openStaffManagement() {
        if (!currentUser.isAdmin()) {
            showInfoDialog("Only Administrators can access Staff Management.", "error");
            return;
        }

        try {
            StaffFrame staffFrame = new StaffFrame(currentUser);
            staffFrame.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
            showInfoDialog("Error opening staff management: " + e.getMessage(), "error");
        }
    }

    private void openSettings() {
        if (!currentUser.isAdmin()) {
            showInfoDialog("Only Administrators can access Settings.", "error");
            return;
        }

        try {
            SettingsFrame settingsFrame = new SettingsFrame(currentUser);
            settingsFrame.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
            showInfoDialog("Error opening settings: " + e.getMessage(), "error");
        }
    }


    private void showParkingSpaces() {
        String[] floors = {"B1", "B2", "B3", "B4", "B5"};
        String selectedFloor = (String) JOptionPane.showInputDialog(
                this,
                "Select floor to view:",
                "Parking Spaces",
                JOptionPane.QUESTION_MESSAGE,
                null,
                floors,
                currentFloor
        );

        if (selectedFloor != null && !selectedFloor.equals(currentFloor)) {
            currentFloor = selectedFloor;
            loadParkingSpots();
            showInfoDialog("Showing floor " + currentFloor, "info");
        }
    }

    private void showInfoDialog(String message, String type) {
        String icon = "ℹ️";
        Color color = Constants.PRIMARY_BLUE;
        String title = "Information";

        if ("error".equals(type)) {
            icon = "";
            color = Constants.ERROR_RED;
            title = "Error";
        } else if ("success".equals(type)) {
            icon = "";
            color = Constants.SUCCESS_GREEN;
            title = "Success";
        } else if ("warning".equals(type)) {
            icon = "⚠";
            color = Constants.WARNING_ORANGE;
            title = "Warning";
        }

        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel createTopBar() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Constants.BORDER_GRAY),
                new EmptyBorder(0, Constants.SPACING_CARD, 0, Constants.SPACING_CARD)
        ));
        topBar.setPreferredSize(new Dimension(getWidth(), Constants.HEADER_HEIGHT));

        // Left side - Page title
        JLabel titleLabel = new JLabel("Parking Manager");
        titleLabel.setFont(Constants.FONT_PAGE_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        topBar.add(titleLabel, BorderLayout.WEST);

        // Right side - Search and controls
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, Constants.SPACING_BUTTONS, 0));
        rightPanel.setOpaque(false);

        // Search field
        ModernTextField searchField = new ModernTextField(15);
        searchField.setPlaceholder("Search vehicles...");
        searchField.setPreferredSize(new Dimension(250, Constants.INPUT_HEIGHT));
        rightPanel.add(searchField);

        // Notification bell
        JLabel bellLabel = new JLabel("🔔");
        bellLabel.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        bellLabel.setForeground(Constants.TEXT_GRAY);
        bellLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        bellLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                showInfoDialog("No new notifications", "info");
            }
        });
        rightPanel.add(bellLabel);

        // Time display
        timeLabel = new JLabel();
        timeLabel.setFont(Constants.FONT_VALUE);
        timeLabel.setForeground(Constants.TEXT_GRAY);
        rightPanel.add(timeLabel);

        topBar.add(rightPanel, BorderLayout.EAST);

        return topBar;
    }

    private JPanel createMainContent() {
        JPanel mainContent = new JPanel(new BorderLayout());
        mainContent.setBackground(Constants.BACKGROUND_LIGHT);
        mainContent.setBorder(new EmptyBorder(Constants.SPACING_CARD, 0, 0, 0));

        // Top section
        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setOpaque(false);
        topSection.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));

        // Floor selector
        JPanel floorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        floorPanel.setOpaque(false);

        JLabel floorLabel = new JLabel("Floor:");
        floorLabel.setFont(Constants.FONT_LABEL);
        floorLabel.setForeground(Constants.TEXT_GRAY);
        floorPanel.add(floorLabel);

        String[] floors = {"B1", "B2", "B3", "B4", "B5"};
        ButtonGroup floorGroup = new ButtonGroup();

        for (String floor : floors) {
            JRadioButton floorBtn = new JRadioButton(floor);
            floorBtn.setFont(Constants.FONT_VALUE);
            floorBtn.setForeground(Constants.TEXT_DARK);
            floorBtn.setOpaque(false);
            floorBtn.setFocusPainted(false);
            floorBtn.setSelected(floor.equals(currentFloor));

            if (floor.equals(currentFloor)) {
                floorBtn.setForeground(Constants.PRIMARY_BLUE);
                floorBtn.setFont(Constants.FONT_LABEL);
            }

            floorBtn.addActionListener(e -> {
                currentFloor = floor;
                loadParkingSpots();

                for (Component comp : floorPanel.getComponents()) {
                    if (comp instanceof JRadioButton) {
                        JRadioButton btn = (JRadioButton) comp;
                        if (btn.getText().equals(currentFloor)) {
                            btn.setForeground(Constants.PRIMARY_BLUE);
                            btn.setFont(Constants.FONT_LABEL);
                        } else {
                            btn.setForeground(Constants.TEXT_DARK);
                            btn.setFont(Constants.FONT_VALUE);
                        }
                    }
                }
            });

            floorGroup.add(floorBtn);
            floorPanel.add(floorBtn);
        }

        topSection.add(floorPanel, BorderLayout.WEST);

        // Stats and action buttons
        JPanel rightTopPanel = new JPanel(new BorderLayout());
        rightTopPanel.setOpaque(false);

        // Stats
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 0));
        statsPanel.setOpaque(false);

        statsLabel = new JLabel("0 Filled • 0 Empty");
        statsLabel.setFont(Constants.FONT_SECTION_TITLE);
        statsLabel.setForeground(Constants.TEXT_DARK);
        statsPanel.add(statsLabel);

        rightTopPanel.add(statsPanel, BorderLayout.NORTH);

        // Action buttons
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, Constants.SPACING_BUTTONS, 10));
        actionPanel.setOpaque(false);

        ModernButton reportBtn = new ModernButton("Report Problem");
        reportBtn.setBackgroundColor(Constants.ERROR_RED);
        reportBtn.setFont(Constants.FONT_BUTTON);
        reportBtn.addActionListener(e -> openProblems());
        actionPanel.add(reportBtn);

        ModernButton entryBtn = new ModernButton("Entry");
        entryBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        entryBtn.setFont(Constants.FONT_BUTTON);
        entryBtn.addActionListener(e -> openAddVehicle());
        actionPanel.add(entryBtn);

        ModernButton exitBtn = new ModernButton("Exit");
        exitBtn.setBackgroundColor(Constants.WARNING_ORANGE);
        exitBtn.setFont(Constants.FONT_BUTTON);
        exitBtn.addActionListener(e -> openExitVehicle());
        actionPanel.add(exitBtn);

        rightTopPanel.add(actionPanel, BorderLayout.SOUTH);

        topSection.add(rightTopPanel, BorderLayout.EAST);

        mainContent.add(topSection, BorderLayout.NORTH);

        // Parking grid
        parkingGridPanel = new JPanel(new GridLayout(0, 8, Constants.SPACING_GRID, Constants.SPACING_GRID));
        parkingGridPanel.setOpaque(false);

        JScrollPane scrollPane = new JScrollPane(parkingGridPanel);
        scrollPane.setBorder(null);
        scrollPane.setBackground(Constants.BACKGROUND_LIGHT);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        mainContent.add(scrollPane, BorderLayout.CENTER);

        return mainContent;
    }

    public void loadParkingSpots() {
        parkingGridPanel.removeAll();

        String query = "SELECT slot_number, status FROM parking_slots WHERE floor = ? ORDER BY " +
                "CAST(SUBSTRING(slot_number, 2) AS UNSIGNED)";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, currentFloor);
            ResultSet rs = pstmt.executeQuery();

            int filled = 0;
            int empty = 0;
            List<JPanel> spotCards = new ArrayList<>();

            while (rs.next()) {
                String slotNumber = rs.getString("slot_number");
                String status = rs.getString("status");

                if ("OCCUPIED".equals(status)) {
                    filled++;
                } else {
                    empty++;
                }

                spotCards.add(createParkingSpotCard(slotNumber, status));
            }

            for (JPanel card : spotCards) {
                parkingGridPanel.add(card);
            }

            statsLabel.setText(filled + " Filled • " + empty + " Empty");

        } catch (Exception e) {
            e.printStackTrace();
            showInfoDialog("Error loading parking spots: " + e.getMessage(), "error");
        }

        parkingGridPanel.revalidate();
        parkingGridPanel.repaint();
    }

    private JPanel createParkingSpotCard(String slotNumber, String status) {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1),
                new EmptyBorder(15, 5, 15, 5)
        ));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = GridBagConstraints.REMAINDER;
        gbc.insets = new Insets(2, 2, 2, 2);

        // Status indicator
        JPanel indicator = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor("AVAILABLE".equals(status) ? AVAILABLE_COLOR : OCCUPIED_COLOR);
                g2.fillOval(0, 0, 15, 15);
            }
        };
        indicator.setPreferredSize(new Dimension(15, 15));
        indicator.setOpaque(false);
        card.add(indicator, gbc);

        // Slot number
        JLabel slotLabel = new JLabel(slotNumber);
        slotLabel.setFont(Constants.FONT_SUBSECTION);
        slotLabel.setForeground(Constants.TEXT_DARK);
        card.add(slotLabel, gbc);

        // Status text
        JLabel statusLabel = new JLabel(status);
        statusLabel.setFont(Constants.FONT_SMALL);
        statusLabel.setForeground("AVAILABLE".equals(status) ? AVAILABLE_COLOR : OCCUPIED_COLOR);
        card.add(statusLabel, gbc);

        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if ("AVAILABLE".equals(status)) {
                    int result = JOptionPane.showConfirmDialog(
                            DashboardFrame.this,
                            "Add vehicle to slot " + slotNumber + "?",
                            "Park Vehicle",
                            JOptionPane.YES_NO_OPTION
                    );
                    if (result == JOptionPane.YES_OPTION) {
                        openAddVehicle();
                    }
                } else {
                    int result = JOptionPane.showConfirmDialog(
                            DashboardFrame.this,
                            "Slot " + slotNumber + " is occupied. Process exit?",
                            "Exit Vehicle",
                            JOptionPane.YES_NO_OPTION
                    );
                    if (result == JOptionPane.YES_OPTION) {
                        openExitVehicle();
                    }
                }
            }

            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                card.setBackground(new Color(0, 0, 0, 3));
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                card.setBackground(Color.WHITE);
            }
        });

        return card;
    }

    private void openAddVehicle() {
        AddVehicleFrame addFrame = new AddVehicleFrame(currentUser);
        addFrame.setVisible(true);
    }

    private void openExitVehicle() {
        ExitVehicleFrame exitFrame = new ExitVehicleFrame(currentUser);
        exitFrame.setVisible(true);
    }

    private void startClock() {
        clockTimer = new Timer(1000, e -> {
            LocalDateTime now = LocalDateTime.now();
            timeLabel.setText(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        });
        clockTimer.start();
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Logout",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            clockTimer.stop();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}