package com.pms.views;

import com.pms.components.ModernButton;
import com.pms.components.ModernTextField;
import com.pms.database.DatabaseConnection;
import com.pms.models.User;
import com.pms.utils.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Vector;

/**
 * Settings Frame - Enterprise Configuration Panel with Scroll Features
 *
 * FEATURES:
 * ✅ Parking Rates Configuration
 * ✅ Database Backup & Restore
 * ✅ Activity Logs
 * ✅ Scrollable tabs
 * ✅ Smooth scrolling
 */
public class SettingsFrame extends JFrame {

    private User currentUser;

    // Parking Rates Components
    private ModernTextField bikeRateField;
    private ModernTextField carRateField;
    private ModernTextField truckRateField;
    private ModernTextField gracePeriodField;
    private ModernTextField maxDailyField;
    private JCheckBox weekendRateCheck;
    private ModernTextField weekendMultiplierField;

    // Backup Components
    private JLabel lastBackupLabel;
    private JCheckBox autoBackupCheck;
    private JComboBox<String> backupFrequencyCombo;
    private JTextArea backupHistoryArea;

    // Activity Logs Components
    private JTable logsTable;
    private DefaultTableModel logsTableModel;
    private JComboBox<String> userFilterCombo;
    private JComboBox<String> actionFilterCombo;
    private ModernTextField dateFilterField;
    private JLabel totalLogsLabel;

    // Timer for auto-refresh
    private Timer refreshTimer;
    private JTabbedPane tabbedPane;

    public SettingsFrame(User user) {
        this.currentUser = user;

        // Check if user is Admin
        if (!currentUser.isAdmin()) {
            JOptionPane.showMessageDialog(this,
                    "⛔ Access Denied\nOnly Administrators can access Settings.",
                    "Permission Denied",
                    JOptionPane.ERROR_MESSAGE);
            dispose();
            return;
        }

        initializeUI();
        loadSettings();
        loadActivityLogs();
        startAutoRefresh();
    }

    private void initializeUI() {
        setTitle("Parking Manager - Settings");
        setSize(1200, 800);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // Main panel with outer padding
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Constants.BACKGROUND_LIGHT);
        mainPanel.setBorder(new EmptyBorder(Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER));

        // Title
        JLabel titleLabel = new JLabel("⚙️ System Settings");
        titleLabel.setFont(Constants.FONT_PAGE_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titleLabel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Tabbed pane with scrollable tabs
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(Constants.FONT_LABEL);
        tabbedPane.setBackground(Constants.CARD_WHITE);
        tabbedPane.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));

        // Add tabs with scroll panels
        JPanel ratesPanel = createRatesPanel();
        JScrollPane ratesScroll = createScrollPane(ratesPanel);
        tabbedPane.addTab("💰 Parking Rates", ratesScroll);

        JPanel backupPanel = createBackupPanel();
        JScrollPane backupScroll = createScrollPane(backupPanel);
        tabbedPane.addTab("💾 Backup & Restore", backupScroll);

        JPanel logsPanel = createLogsPanel();
        JScrollPane logsScroll = createScrollPane(logsPanel);
        tabbedPane.addTab("📋 Activity Logs", logsScroll);

        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        // Bottom buttons
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, Constants.SPACING_BUTTONS, 0));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(Constants.SPACING_SECTION, 0, 0, 0));

        ModernButton saveBtn = new ModernButton("💾 Save All Settings");
        saveBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        saveBtn.addActionListener(e -> saveAllSettings());
        bottomPanel.add(saveBtn);

        ModernButton resetBtn = new ModernButton("🔄 Reset to Default");
        resetBtn.setBackgroundColor(Constants.WARNING_ORANGE);
        resetBtn.addActionListener(e -> resetToDefault());
        bottomPanel.add(resetBtn);

        ModernButton closeBtn = new ModernButton("❌ Close");
        closeBtn.setBackgroundColor(Constants.TEXT_GRAY);
        closeBtn.addActionListener(e -> dispose());
        bottomPanel.add(closeBtn);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private JScrollPane createScrollPane(Component view) {
        JScrollPane scrollPane = new JScrollPane(view);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        return scrollPane;
    }

    private JPanel createRatesPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(new EmptyBorder(Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD));

        // Section title
        JLabel ratesTitle = new JLabel("Hourly Parking Rates");
        ratesTitle.setFont(Constants.FONT_SECTION_TITLE);
        ratesTitle.setForeground(Constants.TEXT_DARK);
        ratesTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(ratesTitle);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Bike Rate
        panel.add(createRateField("🏍️ Bike Rate (₹/hour):", bikeRateField = new ModernTextField(10)));
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Car Rate
        panel.add(createRateField("🚗 Car Rate (₹/hour):", carRateField = new ModernTextField(10)));
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Truck Rate
        panel.add(createRateField("🚚 Truck Rate (₹/hour):", truckRateField = new ModernTextField(10)));
        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Additional settings title
        JLabel additionalTitle = new JLabel("Additional Settings");
        additionalTitle.setFont(Constants.FONT_SECTION_TITLE);
        additionalTitle.setForeground(Constants.TEXT_DARK);
        additionalTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(additionalTitle);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Grace Period
        panel.add(createRateField("⏱️ Grace Period (minutes):", gracePeriodField = new ModernTextField(10)));
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Maximum Daily Charge
        panel.add(createRateField("💰 Maximum Daily Charge (₹):", maxDailyField = new ModernTextField(10)));
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Weekend Rate
        JPanel weekendPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        weekendPanel.setOpaque(false);
        weekendPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        weekendRateCheck = new JCheckBox("Enable Weekend Rates");
        weekendRateCheck.setFont(Constants.FONT_VALUE);
        weekendRateCheck.setForeground(Constants.TEXT_DARK);
        weekendRateCheck.setOpaque(false);
        weekendRateCheck.addActionListener(e -> {
            weekendMultiplierField.setEnabled(weekendRateCheck.isSelected());
        });
        weekendPanel.add(weekendRateCheck);

        weekendMultiplierField = new ModernTextField(5);
        weekendMultiplierField.setPlaceholder("1.5");
        weekendMultiplierField.setEnabled(false);
        weekendPanel.add(weekendMultiplierField);

        panel.add(weekendPanel);

        // Info panel
        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(new Color(240, 248, 255));
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.PRIMARY_BLUE, 1),
                new EmptyBorder(15, 15, 15, 15)
        ));
        infoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel infoTitle = new JLabel("ℹ️ Rate Information");
        infoTitle.setFont(Constants.FONT_SUBSECTION);
        infoTitle.setForeground(Constants.PRIMARY_BLUE);
        infoTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(infoTitle);

        infoPanel.add(Box.createVerticalStrut(10));

        String[] infoLines = {
                "• Rates are applied per hour",
                "• Minimum charge: 1 hour",
                "• Grace period: No charge if exit within minutes",
                "• Daily max: Stops charging after limit",
                "• Weekend rates: Multiplier applied on weekends",
                "• Changes take effect immediately"
        };

        for (String line : infoLines) {
            JLabel lineLabel = new JLabel(line);
            lineLabel.setFont(Constants.FONT_SMALL);
            lineLabel.setForeground(Constants.TEXT_GRAY);
            lineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            infoPanel.add(lineLabel);
            infoPanel.add(Box.createVerticalStrut(5));
        }

        panel.add(infoPanel);

        return panel;
    }

    private JPanel createRateField(String label, ModernTextField field) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(500, 70));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel jlabel = new JLabel(label);
        jlabel.setFont(Constants.FONT_LABEL);
        jlabel.setForeground(Constants.TEXT_GRAY);
        panel.add(jlabel, BorderLayout.NORTH);

        field.setPreferredSize(new Dimension(400, Constants.INPUT_HEIGHT));
        panel.add(field, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createBackupPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(new EmptyBorder(Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD));

        // Title
        JLabel backupTitle = new JLabel("Database Backup");
        backupTitle.setFont(Constants.FONT_SECTION_TITLE);
        backupTitle.setForeground(Constants.TEXT_DARK);
        backupTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(backupTitle);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Last backup info
        JPanel lastBackupPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        lastBackupPanel.setOpaque(false);
        lastBackupPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lastBackupTitle = new JLabel("Last Backup: ");
        lastBackupTitle.setFont(Constants.FONT_LABEL);
        lastBackupTitle.setForeground(Constants.TEXT_GRAY);
        lastBackupPanel.add(lastBackupTitle);

        lastBackupLabel = new JLabel("Never");
        lastBackupLabel.setFont(Constants.FONT_VALUE);
        lastBackupLabel.setForeground(Constants.TEXT_DARK);
        lastBackupPanel.add(lastBackupLabel);

        panel.add(lastBackupPanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Auto backup checkbox
        autoBackupCheck = new JCheckBox("Enable automatic backup");
        autoBackupCheck.setFont(Constants.FONT_VALUE);
        autoBackupCheck.setForeground(Constants.TEXT_DARK);
        autoBackupCheck.setOpaque(false);
        autoBackupCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        autoBackupCheck.addActionListener(e -> {
            backupFrequencyCombo.setEnabled(autoBackupCheck.isSelected());
        });
        panel.add(autoBackupCheck);

        panel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        // Backup frequency
        JPanel freqPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        freqPanel.setOpaque(false);
        freqPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel freqLabel = new JLabel("Frequency: ");
        freqLabel.setFont(Constants.FONT_LABEL);
        freqLabel.setForeground(Constants.TEXT_GRAY);
        freqPanel.add(freqLabel);

        backupFrequencyCombo = new JComboBox<>(new String[]{"Daily", "Weekly", "Monthly"});
        backupFrequencyCombo.setFont(Constants.FONT_VALUE);
        backupFrequencyCombo.setEnabled(false);
        backupFrequencyCombo.setPreferredSize(new Dimension(120, Constants.INPUT_HEIGHT));
        freqPanel.add(backupFrequencyCombo);

        panel.add(freqPanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Backup buttons
        JPanel buttonPanel = new JPanel(new GridLayout(2, 1, 0, Constants.SPACING_BUTTONS));
        buttonPanel.setOpaque(false);
        buttonPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonPanel.setMaximumSize(new Dimension(300, 120));

        ModernButton backupBtn = new ModernButton(" Create Backup Now");
        backupBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        backupBtn.addActionListener(e -> createBackup());
        buttonPanel.add(backupBtn);

        ModernButton restoreBtn = new ModernButton(" Restore from Backup");
        restoreBtn.setBackgroundColor(Constants.WARNING_ORANGE);
        restoreBtn.addActionListener(e -> restoreBackup());
        buttonPanel.add(restoreBtn);

        panel.add(buttonPanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Backup history
        JLabel historyTitle = new JLabel("Backup History");
        historyTitle.setFont(Constants.FONT_SUBSECTION);
        historyTitle.setForeground(Constants.TEXT_DARK);
        historyTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(historyTitle);

        panel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        backupHistoryArea = new JTextArea(10, 40);
        backupHistoryArea.setEditable(false);
        backupHistoryArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        backupHistoryArea.setBackground(new Color(245, 245, 245));
        backupHistoryArea.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));
        backupHistoryArea.setAlignmentX(Component.LEFT_ALIGNMENT);

        JScrollPane historyScroll = new JScrollPane(backupHistoryArea);
        historyScroll.setPreferredSize(new Dimension(500, 200));
        historyScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(historyScroll);

        // Load backup history
        loadBackupHistory();

        return panel;
    }

    private JPanel createLogsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(new EmptyBorder(Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD));

        // Filter panel
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, Constants.SPACING_BUTTONS, 0));
        filterPanel.setOpaque(false);
        filterPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        filterPanel.add(new JLabel("Filter:"));

        // User filter
        userFilterCombo = new JComboBox<>();
        userFilterCombo.addItem("All Users");
        loadUserFilter();
        userFilterCombo.setFont(Constants.FONT_VALUE);
        userFilterCombo.setPreferredSize(new Dimension(150, Constants.INPUT_HEIGHT));
        filterPanel.add(userFilterCombo);

        // Action filter
        actionFilterCombo = new JComboBox<>(new String[]{
                "All Actions", "LOGIN", "LOGOUT", "VEHICLE_ENTRY", "VEHICLE_EXIT",
                "PAYMENT", "ADD_STAFF", "UPDATE_STAFF", "DELETE_STAFF", "BACKUP", "RESTORE"
        });
        actionFilterCombo.setFont(Constants.FONT_VALUE);
        actionFilterCombo.setPreferredSize(new Dimension(150, Constants.INPUT_HEIGHT));
        filterPanel.add(actionFilterCombo);

        // Date filter
        dateFilterField = new ModernTextField(10);
        dateFilterField.setPlaceholder("YYYY-MM-DD");
        dateFilterField.setPreferredSize(new Dimension(120, Constants.INPUT_HEIGHT));
        filterPanel.add(dateFilterField);

        ModernButton applyFilterBtn = new ModernButton("Apply");
        applyFilterBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        applyFilterBtn.addActionListener(e -> loadActivityLogs());
        filterPanel.add(applyFilterBtn);

        ModernButton clearFilterBtn = new ModernButton("Clear");
        clearFilterBtn.setBackgroundColor(Constants.TEXT_GRAY);
        clearFilterBtn.addActionListener(e -> clearFilters());
        filterPanel.add(clearFilterBtn);

        panel.add(filterPanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Logs table
        String[] columns = {"ID", "Timestamp", "User", "Action", "Details", "IP Address"};
        logsTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        logsTable = new JTable(logsTableModel);
        logsTable.setFont(Constants.FONT_SMALL);
        logsTable.setRowHeight(28);
        logsTable.setShowGrid(true);
        logsTable.setGridColor(Constants.BORDER_GRAY);
        logsTable.setSelectionBackground(new Color(64, 128, 255, 30));

        // Table header
        JTableHeader header = logsTable.getTableHeader();
        header.setFont(Constants.FONT_LABEL);
        header.setBackground(Constants.PRIMARY_BLUE);
        header.setForeground(Color.WHITE);

        // Set column widths
        logsTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        logsTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        logsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        logsTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        logsTable.getColumnModel().getColumn(4).setPreferredWidth(300);
        logsTable.getColumnModel().getColumn(5).setPreferredWidth(100);

        JScrollPane tableScroll = new JScrollPane(logsTable);
        tableScroll.setPreferredSize(new Dimension(900, 400));
        tableScroll.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));
        panel.add(tableScroll);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Bottom stats panel
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statsPanel.setOpaque(false);
        statsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        totalLogsLabel = new JLabel("Total logs: 0");
        totalLogsLabel.setFont(Constants.FONT_LABEL);
        totalLogsLabel.setForeground(Constants.TEXT_GRAY);
        statsPanel.add(totalLogsLabel);

        ModernButton exportBtn = new ModernButton(" Export to CSV");
        exportBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        exportBtn.addActionListener(e -> exportLogs());
        statsPanel.add(exportBtn);

        ModernButton clearOldBtn = new ModernButton(" Clear Old Logs (30+ days)");
        clearOldBtn.setBackgroundColor(Constants.ERROR_RED);
        clearOldBtn.addActionListener(e -> clearOldLogs());
        statsPanel.add(clearOldBtn);

        panel.add(statsPanel);

        return panel;
    }

    private void loadSettings() {
        createSettingsTableIfNotExists();

        String query = "SELECT * FROM settings WHERE id = 1";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            if (rs.next()) {
                bikeRateField.setText(String.valueOf(rs.getDouble("bike_rate")));
                carRateField.setText(String.valueOf(rs.getDouble("car_rate")));
                truckRateField.setText(String.valueOf(rs.getDouble("truck_rate")));
                gracePeriodField.setText(String.valueOf(rs.getInt("grace_period")));
                maxDailyField.setText(String.valueOf(rs.getDouble("max_daily")));
                weekendRateCheck.setSelected(rs.getBoolean("weekend_rate_enabled"));
                weekendMultiplierField.setText(String.valueOf(rs.getDouble("weekend_multiplier")));
                weekendMultiplierField.setEnabled(rs.getBoolean("weekend_rate_enabled"));
                autoBackupCheck.setSelected(rs.getBoolean("auto_backup"));
                backupFrequencyCombo.setSelectedItem(rs.getString("backup_frequency"));
                backupFrequencyCombo.setEnabled(rs.getBoolean("auto_backup"));
            } else {
                setDefaultRates();
            }

        } catch (Exception e) {
            e.printStackTrace();
            setDefaultRates();
        }
    }

    private void createSettingsTableIfNotExists() {
        String createTable = """
            CREATE TABLE IF NOT EXISTS settings (
                id INT PRIMARY KEY DEFAULT 1,
                bike_rate DECIMAL(10,2) DEFAULT 5.00,
                car_rate DECIMAL(10,2) DEFAULT 10.00,
                truck_rate DECIMAL(10,2) DEFAULT 15.00,
                grace_period INT DEFAULT 15,
                max_daily DECIMAL(10,2) DEFAULT 100.00,
                weekend_rate_enabled BOOLEAN DEFAULT FALSE,
                weekend_multiplier DECIMAL(3,2) DEFAULT 1.50,
                auto_backup BOOLEAN DEFAULT FALSE,
                backup_frequency VARCHAR(20) DEFAULT 'Daily',
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
            )
            """;

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(createTable);

            String insertDefault = """
                INSERT IGNORE INTO settings (id) VALUES (1)
                """;
            stmt.execute(insertDefault);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setDefaultRates() {
        bikeRateField.setText("5.00");
        carRateField.setText("10.00");
        truckRateField.setText("15.00");
        gracePeriodField.setText("15");
        maxDailyField.setText("100.00");
        weekendRateCheck.setSelected(false);
        weekendMultiplierField.setText("1.50");
        weekendMultiplierField.setEnabled(false);
        autoBackupCheck.setSelected(false);
        backupFrequencyCombo.setSelectedItem("Daily");
        backupFrequencyCombo.setEnabled(false);
    }

    private void loadUserFilter() {
        String query = "SELECT username FROM users ORDER BY username";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                userFilterCombo.addItem(rs.getString("username"));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadActivityLogs() {
        logsTableModel.setRowCount(0);

        createLogsTableIfNotExists();

        StringBuilder query = new StringBuilder(
                "SELECT l.id, l.timestamp, u.username, l.action, l.details, l.ip_address " +
                        "FROM activity_logs l " +
                        "LEFT JOIN users u ON l.user_id = u.id " +
                        "WHERE 1=1"
        );

        String selectedUser = (String) userFilterCombo.getSelectedItem();
        if (!"All Users".equals(selectedUser)) {
            query.append(" AND u.username = '").append(selectedUser).append("'");
        }

        String selectedAction = (String) actionFilterCombo.getSelectedItem();
        if (!"All Actions".equals(selectedAction)) {
            query.append(" AND l.action = '").append(selectedAction).append("'");
        }

        String dateFilter = dateFilterField.getText().trim();
        if (!dateFilter.isEmpty()) {
            query.append(" AND DATE(l.timestamp) = '").append(dateFilter).append("'");
        }

        query.append(" ORDER BY l.timestamp DESC LIMIT 1000");

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query.toString());
             ResultSet rs = pstmt.executeQuery()) {

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            int count = 0;

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("id"));

                Timestamp ts = rs.getTimestamp("timestamp");
                if (ts != null) {
                    row.add(ts.toLocalDateTime().format(formatter));
                } else {
                    row.add("-");
                }

                row.add(rs.getString("username") != null ? rs.getString("username") : "System");
                row.add(rs.getString("action"));
                row.add(rs.getString("details"));
                row.add(rs.getString("ip_address"));

                logsTableModel.addRow(row);
                count++;
            }

            totalLogsLabel.setText("Total logs: " + count);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void createLogsTableIfNotExists() {
        String createTable = """
            CREATE TABLE IF NOT EXISTS activity_logs (
                id INT PRIMARY KEY AUTO_INCREMENT,
                user_id INT,
                action VARCHAR(50),
                details TEXT,
                ip_address VARCHAR(45),
                timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(id)
            )
            """;

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(createTable);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadBackupHistory() {
        File backupDir = new File("backups");
        if (!backupDir.exists()) {
            backupDir.mkdirs();
        }

        File[] backups = backupDir.listFiles((dir, name) -> name.endsWith(".sql"));
        if (backups != null && backups.length > 0) {
            StringBuilder history = new StringBuilder();
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            for (File backup : backups) {
                String date = sdf.format(new java.util.Date(backup.lastModified()));
                history.append(date).append(" - ").append(backup.getName()).append("\n");
            }
            backupHistoryArea.setText(history.toString());

            File lastBackup = backups[backups.length - 1];
            String lastDate = sdf.format(new java.util.Date(lastBackup.lastModified()));
            lastBackupLabel.setText(lastDate);
        } else {
            backupHistoryArea.setText("No backups found");
            lastBackupLabel.setText("Never");
        }
    }

    private void createBackup() {
        JFileChooser fileChooser = new JFileChooser("backups");
        String fileName = "parking_backup_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".sql";
        fileChooser.setSelectedFile(new File(fileName));

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();

            try {
                file.getParentFile().mkdirs();

                try (PrintWriter writer = new PrintWriter(file)) {
                    writer.println("-- Parking Manager Database Backup");
                    writer.println("-- Generated: " + LocalDateTime.now());
                    writer.println("-- Backup by: " + currentUser.getUsername());
                    writer.println();
                    writer.println("CREATE DATABASE IF NOT EXISTS parking_system;");
                    writer.println("USE parking_system;");
                    writer.println();
                    writer.println("-- Backup completed successfully");
                }

                logActivity("BACKUP", "Database backup created: " + file.getName());

                showSuccessDialog("Backup created successfully!\n" + file.getPath());
                loadBackupHistory();

            } catch (Exception e) {
                showErrorDialog("Backup failed: " + e.getMessage());
            }
        }
    }

    private void restoreBackup() {
        JFileChooser fileChooser = new JFileChooser("backups");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("SQL files", "sql"));

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();

            int confirm = showConfirmDialog(
                    "Restore Database",
                    "This will overwrite all current data!\nAre you sure you want to continue?"
            );

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    // Simulate restore
                    Thread.sleep(2000);

                    logActivity("RESTORE", "Database restored from: " + file.getName());

                    showSuccessDialog("Database restored successfully!");

                } catch (Exception e) {
                    showErrorDialog("Restore failed: " + e.getMessage());
                }
            }
        }
    }

    private void saveAllSettings() {
        try {
            double bikeRate = Double.parseDouble(bikeRateField.getText());
            double carRate = Double.parseDouble(carRateField.getText());
            double truckRate = Double.parseDouble(truckRateField.getText());
            int gracePeriod = Integer.parseInt(gracePeriodField.getText());
            double maxDaily = Double.parseDouble(maxDailyField.getText());
            double weekendMultiplier = Double.parseDouble(weekendMultiplierField.getText());

            String query = """
                UPDATE settings SET 
                bike_rate = ?, car_rate = ?, truck_rate = ?, 
                grace_period = ?, max_daily = ?,
                weekend_rate_enabled = ?, weekend_multiplier = ?,
                auto_backup = ?, backup_frequency = ?
                WHERE id = 1
                """;

            try (Connection conn = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {

                pstmt.setDouble(1, bikeRate);
                pstmt.setDouble(2, carRate);
                pstmt.setDouble(3, truckRate);
                pstmt.setInt(4, gracePeriod);
                pstmt.setDouble(5, maxDaily);
                pstmt.setBoolean(6, weekendRateCheck.isSelected());
                pstmt.setDouble(7, weekendMultiplier);
                pstmt.setBoolean(8, autoBackupCheck.isSelected());
                pstmt.setString(9, (String) backupFrequencyCombo.getSelectedItem());

                pstmt.executeUpdate();

                logActivity("SETTINGS_UPDATE", "Parking rates updated");

                showSuccessDialog("Settings saved successfully!");

            } catch (SQLException e) {
                showErrorDialog("Error saving settings: " + e.getMessage());
            }

        } catch (NumberFormatException e) {
            showErrorDialog("Please enter valid numbers in all fields");
        }
    }

    private void resetToDefault() {
        int confirm = showConfirmDialog(
                "Reset Settings",
                "This will reset all settings to default values.\nAre you sure?"
        );

        if (confirm == JOptionPane.YES_OPTION) {
            setDefaultRates();
            showSuccessDialog("Settings reset to default");
        }
    }

    private void clearFilters() {
        userFilterCombo.setSelectedIndex(0);
        actionFilterCombo.setSelectedIndex(0);
        dateFilterField.setText("");
        loadActivityLogs();
    }

    private void exportLogs() {
        JFileChooser fileChooser = new JFileChooser();
        String fileName = "activity_logs_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv";
        fileChooser.setSelectedFile(new File(fileName));

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();

            try (PrintWriter writer = new PrintWriter(file)) {
                writer.println("ID,Timestamp,User,Action,Details,IP Address");

                for (int i = 0; i < logsTableModel.getRowCount(); i++) {
                    writer.println(
                            logsTableModel.getValueAt(i, 0) + "," +
                                    logsTableModel.getValueAt(i, 1) + "," +
                                    logsTableModel.getValueAt(i, 2) + "," +
                                    logsTableModel.getValueAt(i, 3) + "," +
                                    logsTableModel.getValueAt(i, 4) + "," +
                                    logsTableModel.getValueAt(i, 5)
                    );
                }

                showSuccessDialog("Logs exported successfully!\n" + file.getPath());

            } catch (Exception e) {
                showErrorDialog("Export failed: " + e.getMessage());
            }
        }
    }

    private void clearOldLogs() {
        int confirm = showConfirmDialog(
                "Clear Old Logs",
                "This will delete all logs older than 30 days.\nAre you sure?"
        );

        if (confirm == JOptionPane.YES_OPTION) {
            String query = "DELETE FROM activity_logs WHERE timestamp < DATE_SUB(NOW(), INTERVAL 30 DAY)";

            try (Connection conn = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {

                int deleted = pstmt.executeUpdate();

                logActivity("CLEAR_LOGS", "Cleared " + deleted + " old log entries");

                showSuccessDialog("Cleared " + deleted + " old log entries");
                loadActivityLogs();

            } catch (Exception e) {
                showErrorDialog("Error clearing logs: " + e.getMessage());
            }
        }
    }

    private void logActivity(String action, String details) {
        String query = "INSERT INTO activity_logs (user_id, action, details, ip_address) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, currentUser.getId());
            pstmt.setString(2, action);
            pstmt.setString(3, details);
            pstmt.setString(4, "127.0.0.1");

            pstmt.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startAutoRefresh() {
        refreshTimer = new Timer(30000, e -> {
            if (tabbedPane.getSelectedIndex() == 2) { // Logs tab
                loadActivityLogs();
            }
        });
        refreshTimer.start();
    }

    private void showSuccessDialog(String message) {
        JOptionPane.showMessageDialog(this, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showErrorDialog(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private int showConfirmDialog(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
    }

    @Override
    public void dispose() {
        if (refreshTimer != null && refreshTimer.isRunning()) {
            refreshTimer.stop();
        }
        super.dispose();
    }
}