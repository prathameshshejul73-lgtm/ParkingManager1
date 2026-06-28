package com.pms.views;

import com.pms.components.ModernButton;
import com.pms.components.ModernTextField;
import com.pms.database.DatabaseConnection;
import com.pms.models.User;
import com.pms.utils.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.Duration;
import java.util.Vector;

/**
 * Exit Vehicle - Process vehicle exit and payment
 *
 * FIXES APPLIED:
 * ✅ Vehicle selection now works properly
 * ✅ Table rows are clickable
 * ✅ Hidden columns properly managed
 * ✅ Real-time duration calculation
 * ✅ Multiple payment methods
 */
public class ExitVehicleFrame extends JFrame {

    private User currentUser;

    // UI Components
    private ModernTextField searchField;
    private ModernButton refreshBtn;
    private JTable vehiclesTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> tableSorter;
    private JLabel vehicleCountLabel;

    // Details panel components
    private JLabel vehicleNumberValue;
    private JLabel vehicleTypeValue;
    private JLabel entryTimeValue;
    private JLabel durationValue;
    private JLabel slotValue;
    private JLabel amountValue;
    private JComboBox<String> paymentMethodCombo;

    // Selected record data
    private int selectedRecordId = -1;
    private int selectedSlotId = -1;
    private String selectedVehicleNumber = "";
    private String selectedVehicleType = "";
    private double calculatedAmount = 0.0;
    private LocalDateTime entryTime;

    // Timer for updating duration
    private Timer durationTimer;

    // Hourly rates
    private double bikeRate = 5.0;
    private double carRate = 10.0;
    private double suvRate = 15.0;
    private double truckRate = 20.0;
    private double busRate = 25.0;
    private double electricRate = 8.0;
    private double miniTruckRate = 18.0;

    public ExitVehicleFrame(User user) {
        this.currentUser = user;
        initializeUI();
        loadRatesFromDatabase();
        loadParkedVehicles();
        startDurationUpdater();
    }

    private void initializeUI() {
        setTitle("Parking Manager - Exit Vehicle");
        setSize(1200, 700);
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
        JLabel titleLabel = new JLabel("🚗 Exit Vehicle");
        titleLabel.setFont(Constants.FONT_PAGE_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titleLabel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Split pane
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.55);
        splitPane.setBorder(null);
        splitPane.setDividerSize(10);

        // Left panel - Vehicle list (scrollable)
        JPanel leftPanel = createVehicleListPanel();
        JScrollPane leftScroll = new JScrollPane(leftPanel);
        leftScroll.setBorder(null);
        leftScroll.getVerticalScrollBar().setUnitIncrement(16);
        leftScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        splitPane.setLeftComponent(leftScroll);

        // Right panel - Exit details
        JPanel rightPanel = createExitDetailsPanel();
        JScrollPane rightScroll = new JScrollPane(rightPanel);
        rightScroll.setBorder(null);
        rightScroll.getVerticalScrollBar().setUnitIncrement(16);
        rightScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        rightScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        splitPane.setRightComponent(rightScroll);

        mainPanel.add(splitPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JPanel createVehicleListPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1),
                new EmptyBorder(Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD)
        ));

        // Title
        JLabel titleLabel = new JLabel(" Parked Vehicles");
        titleLabel.setFont(Constants.FONT_SECTION_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titleLabel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        // ===== SEARCH PANEL =====
        JPanel searchPanel = new JPanel(new BorderLayout(Constants.SPACING_BUTTONS, 0));
        searchPanel.setOpaque(false);
        searchPanel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));

        searchField = new ModernTextField();
        searchField.setPlaceholder(" Search by vehicle number...");
        searchField.setPreferredSize(new Dimension(300, Constants.INPUT_HEIGHT));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterVehicles(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterVehicles(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterVehicles(); }
        });
        searchPanel.add(searchField, BorderLayout.CENTER);

        refreshBtn = new ModernButton("⟳ Refresh");
        refreshBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        refreshBtn.setPreferredSize(new Dimension(110, Constants.INPUT_HEIGHT));
        refreshBtn.addActionListener(e -> {
            loadParkedVehicles();
            searchField.setText("");
        });
        searchPanel.add(refreshBtn, BorderLayout.EAST);

        panel.add(searchPanel, BorderLayout.NORTH);

        // ===== VEHICLE COUNT =====
        vehicleCountLabel = new JLabel(" 0 vehicles currently parked");
        vehicleCountLabel.setFont(Constants.FONT_SMALL);
        vehicleCountLabel.setForeground(Constants.TEXT_GRAY);
        vehicleCountLabel.setBorder(new EmptyBorder(0, 5, 10, 0));
        panel.add(vehicleCountLabel, BorderLayout.NORTH);

        // ===== TABLE =====
        String[] columns = {"Vehicle No", "Type", "Slot", "Entry Time", "Record ID", "Slot ID"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 4 || columnIndex == 5) {
                    return Integer.class; // Hidden ID columns
                }
                return String.class;
            }
        };

        vehiclesTable = new JTable(tableModel);
        vehiclesTable.setFont(Constants.FONT_VALUE);
        vehiclesTable.setRowHeight(35);
        vehiclesTable.setShowGrid(true);
        vehiclesTable.setGridColor(Constants.BORDER_GRAY);
        vehiclesTable.setSelectionBackground(new Color(64, 128, 255, 100));
        vehiclesTable.setSelectionForeground(Color.BLACK);
        vehiclesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Hide the ID columns
        vehiclesTable.getColumnModel().removeColumn(vehiclesTable.getColumnModel().getColumn(4)); // Hide Record ID
        vehiclesTable.getColumnModel().removeColumn(vehiclesTable.getColumnModel().getColumn(4)); // Hide Slot ID

        // Center align all visible columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < vehiclesTable.getColumnCount(); i++) {
            vehiclesTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        // Style header
        JTableHeader header = vehiclesTable.getTableHeader();
        header.setFont(Constants.FONT_LABEL);
        header.setBackground(Constants.PRIMARY_BLUE);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(100, 40));

        // Set column widths
        vehiclesTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        vehiclesTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        vehiclesTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        vehiclesTable.getColumnModel().getColumn(3).setPreferredWidth(150);

        tableSorter = new TableRowSorter<>(tableModel);
        vehiclesTable.setRowSorter(tableSorter);

        // Add selection listener
        vehiclesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && vehiclesTable.getSelectedRow() != -1) {
                loadSelectedVehicle();
            }
        });

        // Double-click handler
        vehiclesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && vehiclesTable.getSelectedRow() != -1) {
                    // Double-click to auto-process exit
                    processExit();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(vehiclesTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));
        scrollPane.getViewport().setBackground(Constants.CARD_WHITE);
        scrollPane.setPreferredSize(new Dimension(500, 400));

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createExitDetailsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1),
                new EmptyBorder(Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD)
        ));

        // ===== TITLE =====
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titlePanel.setOpaque(false);
        titlePanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel iconLabel = new JLabel("");
        iconLabel.setFont(new Font("Segoe UI", Font.PLAIN, 24));
        iconLabel.setForeground(Constants.PRIMARY_BLUE);
        titlePanel.add(iconLabel);

        JLabel titleLabel = new JLabel("Exit & Payment");
        titleLabel.setFont(Constants.FONT_SECTION_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titlePanel.add(titleLabel);

        panel.add(titlePanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== DETAILS PANEL =====
        JPanel detailsPanel = new JPanel(new GridBagLayout());
        detailsPanel.setOpaque(false);
        detailsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.gridwidth = 1;

        // Row 0: Vehicle Number
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.weightx = 0.4;
        JLabel vehicleLabel = new JLabel("Vehicle No:");
        vehicleLabel.setFont(Constants.FONT_LABEL);
        vehicleLabel.setForeground(Constants.TEXT_GRAY);
        detailsPanel.add(vehicleLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.6;
        vehicleNumberValue = new JLabel("-");
        vehicleNumberValue.setFont(Constants.FONT_VALUE);
        vehicleNumberValue.setForeground(Constants.PRIMARY_BLUE);
        detailsPanel.add(vehicleNumberValue, gbc);

        // Row 1: Vehicle Type
        gbc.gridy = 1;
        gbc.gridx = 0;
        JLabel typeLabel = new JLabel("Vehicle Type:");
        typeLabel.setFont(Constants.FONT_LABEL);
        typeLabel.setForeground(Constants.TEXT_GRAY);
        detailsPanel.add(typeLabel, gbc);

        gbc.gridx = 1;
        vehicleTypeValue = new JLabel("-");
        vehicleTypeValue.setFont(Constants.FONT_VALUE);
        vehicleTypeValue.setForeground(Constants.TEXT_DARK);
        detailsPanel.add(vehicleTypeValue, gbc);

        // Row 2: Entry Time
        gbc.gridy = 2;
        gbc.gridx = 0;
        JLabel entryLabel = new JLabel("Entry Time:");
        entryLabel.setFont(Constants.FONT_LABEL);
        entryLabel.setForeground(Constants.TEXT_GRAY);
        detailsPanel.add(entryLabel, gbc);

        gbc.gridx = 1;
        entryTimeValue = new JLabel("-");
        entryTimeValue.setFont(Constants.FONT_VALUE);
        entryTimeValue.setForeground(Constants.TEXT_DARK);
        detailsPanel.add(entryTimeValue, gbc);

        // Row 3: Duration
        gbc.gridy = 3;
        gbc.gridx = 0;
        JLabel durationLabel = new JLabel("Duration:");
        durationLabel.setFont(Constants.FONT_LABEL);
        durationLabel.setForeground(Constants.TEXT_GRAY);
        detailsPanel.add(durationLabel, gbc);

        gbc.gridx = 1;
        durationValue = new JLabel("-");
        durationValue.setFont(Constants.FONT_VALUE);
        durationValue.setForeground(Constants.WARNING_ORANGE);
        detailsPanel.add(durationValue, gbc);

        // Row 4: Parking Slot
        gbc.gridy = 4;
        gbc.gridx = 0;
        JLabel slotLabel = new JLabel("Parking Slot:");
        slotLabel.setFont(Constants.FONT_LABEL);
        slotLabel.setForeground(Constants.TEXT_GRAY);
        detailsPanel.add(slotLabel, gbc);

        gbc.gridx = 1;
        slotValue = new JLabel("-");
        slotValue.setFont(Constants.FONT_VALUE);
        slotValue.setForeground(Constants.PRIMARY_BLUE);
        detailsPanel.add(slotValue, gbc);

        panel.add(detailsPanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== SEPARATOR =====
        JSeparator separator = new JSeparator();
        separator.setForeground(Constants.BORDER_GRAY);
        separator.setAlignmentX(Component.LEFT_ALIGNMENT);
        separator.setMaximumSize(new Dimension(400, 1));
        panel.add(separator);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== AMOUNT PANEL =====
        JPanel amountPanel = new JPanel(new BorderLayout());
        amountPanel.setOpaque(false);
        amountPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel amountTitle = new JLabel("Total Amount:");
        amountTitle.setFont(Constants.FONT_SUBSECTION);
        amountTitle.setForeground(Constants.TEXT_DARK);
        amountPanel.add(amountTitle, BorderLayout.WEST);

        amountValue = new JLabel("₹0.00");
        amountValue.setFont(new Font("Inter", Font.BOLD, 28));
        amountValue.setForeground(Constants.SUCCESS_GREEN);
        amountValue.setHorizontalAlignment(SwingConstants.RIGHT);
        amountPanel.add(amountValue, BorderLayout.EAST);

        panel.add(amountPanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== PAYMENT METHOD =====
        JLabel paymentLabel = new JLabel("Payment Method");
        paymentLabel.setFont(Constants.FONT_LABEL);
        paymentLabel.setForeground(Constants.TEXT_GRAY);
        paymentLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(paymentLabel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        paymentMethodCombo = new JComboBox<>(new String[]{"💵 Cash", "💳 Card", "📱 UPI", "🏦 Bank Transfer", "💎 Membership"});
        paymentMethodCombo.setFont(Constants.FONT_VALUE);
        paymentMethodCombo.setBackground(Constants.CARD_WHITE);
        paymentMethodCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        paymentMethodCombo.setPreferredSize(new Dimension(400, Constants.INPUT_HEIGHT));
        paymentMethodCombo.setMaximumSize(new Dimension(400, Constants.INPUT_HEIGHT));
        paymentMethodCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(paymentMethodCombo);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== BUTTONS =====
        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, Constants.SPACING_BUTTONS, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonPanel.setMaximumSize(new Dimension(400, 50));

        ModernButton processBtn = new ModernButton("PROCESS EXIT");
        processBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        processBtn.setFont(Constants.FONT_BUTTON);
        processBtn.addActionListener(e -> processExit());
        buttonPanel.add(processBtn);

        ModernButton cancelBtn = new ModernButton("CANCEL");
        cancelBtn.setBackgroundColor(Constants.TEXT_GRAY);
        cancelBtn.setFont(Constants.FONT_BUTTON);
        cancelBtn.addActionListener(e -> {
            stopDurationUpdater();
            dispose();
        });
        buttonPanel.add(cancelBtn);

        panel.add(buttonPanel);

        return panel;
    }

    private void loadRatesFromDatabase() {
        String query = "SELECT bike_rate, car_rate, truck_rate FROM settings WHERE id = 1";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            if (rs.next()) {
                bikeRate = rs.getDouble("bike_rate");
                carRate = rs.getDouble("car_rate");
                truckRate = rs.getDouble("truck_rate");

                // Set other rates based on car rate
                suvRate = carRate * 1.5;
                miniTruckRate = truckRate * 0.9;
                busRate = truckRate * 1.5;
                electricRate = carRate * 0.8;
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadParkedVehicles() {
        tableModel.setRowCount(0);

        String query = "SELECT pr.id, pr.vehicle_number, pr.vehicle_type, " +
                "ps.slot_number, pr.entry_time, ps.id as slot_id " +
                "FROM parking_records pr " +
                "JOIN parking_slots ps ON pr.slot_id = ps.id " +
                "WHERE pr.exit_time IS NULL " +
                "ORDER BY pr.entry_time DESC";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM HH:mm");
            int count = 0;

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getString("vehicle_number"));
                row.add(formatVehicleType(rs.getString("vehicle_type")));
                row.add(rs.getString("slot_number"));

                LocalDateTime entryTime = rs.getTimestamp("entry_time").toLocalDateTime();
                row.add(entryTime.format(formatter));

                // Hidden columns - store IDs
                row.add(rs.getInt("id"));      // Record ID
                row.add(rs.getInt("slot_id")); // Slot ID

                tableModel.addRow(row);
                count++;
            }

            vehicleCountLabel.setText(" " + count + " vehicle" + (count != 1 ? "s" : "") + " currently parked");

        } catch (SQLException e) {
            e.printStackTrace();
            showErrorDialog("Error loading vehicles: " + e.getMessage());
        }
    }

    private String formatVehicleType(String type) {
        switch (type.toUpperCase()) {
            case "BIKE": return " Bike";
            case "CAR": return " Car";
            case "SUV": return " SUV";
            case "TRUCK": return " Truck";
            case "BUS": return " Bus";
            case "ELECTRIC": return "Electric";
            case "MINI_TRUCK": return " Mini Truck";
            default: return type;
        }
    }

    private void filterVehicles() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            tableSorter.setRowFilter(null);
        } else {
            tableSorter.setRowFilter(RowFilter.regexFilter("(?i)" + searchText, 0));
        }
    }

    private void loadSelectedVehicle() {
        int viewRow = vehiclesTable.getSelectedRow();
        if (viewRow < 0) {
            // No row selected
            return;
        }

        try {
            // Convert view row to model row (for sorted/filtered table)
            int modelRow = vehiclesTable.convertRowIndexToModel(viewRow);

            // Get the hidden ID values from the model
            selectedRecordId = (int) tableModel.getValueAt(modelRow, 4);
            selectedSlotId = (int) tableModel.getValueAt(modelRow, 5);
            selectedVehicleNumber = tableModel.getValueAt(modelRow, 0).toString();
            selectedVehicleType = getRawVehicleType(tableModel.getValueAt(modelRow, 1).toString());
            String slotNumber = tableModel.getValueAt(modelRow, 2).toString();

            // Update display with selected vehicle
            vehicleNumberValue.setText(selectedVehicleNumber);
            vehicleTypeValue.setText(tableModel.getValueAt(modelRow, 1).toString());
            slotValue.setText(slotNumber);

            // Load full record details from database
            loadFullRecordDetails();

        } catch (Exception e) {
            e.printStackTrace();
            showErrorDialog("Error loading vehicle details: " + e.getMessage());
        }
    }

    private String getRawVehicleType(String formattedType) {
        if (formattedType.contains("Bike")) return "BIKE";
        if (formattedType.contains("SUV")) return "SUV";
        if (formattedType.contains("Truck")) return "TRUCK";
        if (formattedType.contains("Bus")) return "BUS";
        if (formattedType.contains("Electric")) return "ELECTRIC";
        if (formattedType.contains("Mini")) return "MINI_TRUCK";
        return "CAR";
    }

    private void loadFullRecordDetails() {
        if (selectedRecordId == -1) return;

        String query = "SELECT entry_time FROM parking_records WHERE id = ?";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, selectedRecordId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                entryTime = rs.getTimestamp("entry_time").toLocalDateTime();

                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                entryTimeValue.setText(entryTime.format(formatter));

                updateDuration();
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showErrorDialog("Error loading record details: " + e.getMessage());
        }
    }

    private void updateDuration() {
        if (entryTime == null) return;

        LocalDateTime now = LocalDateTime.now();
        Duration duration = Duration.between(entryTime, now);
        long hours = duration.toHours();
        long minutes = duration.toMinutes() % 60;

        durationValue.setText(String.format("%d hours %02d minutes", hours, minutes));

        calculatedAmount = calculateFee(selectedVehicleType, hours, minutes);
        amountValue.setText(String.format("₹%.2f", calculatedAmount));
    }

    private double calculateFee(String vehicleType, long hours, long minutes) {
        double hourlyRate;

        switch (vehicleType.toUpperCase()) {
            case "BIKE":
                hourlyRate = bikeRate;
                break;
            case "SUV":
                hourlyRate = suvRate;
                break;
            case "TRUCK":
                hourlyRate = truckRate;
                break;
            case "BUS":
                hourlyRate = busRate;
                break;
            case "ELECTRIC":
                hourlyRate = electricRate;
                break;
            case "MINI_TRUCK":
                hourlyRate = miniTruckRate;
                break;
            case "CAR":
            default:
                hourlyRate = carRate;
                break;
        }

        // Calculate total hours (round up to nearest hour if minutes > 0)
        double totalHours = hours + (minutes > 0 ? 1 : 0);
        if (totalHours < 1) totalHours = 1;

        return totalHours * hourlyRate;
    }

    private void startDurationUpdater() {
        durationTimer = new Timer(60000, e -> { // Update every minute
            if (selectedRecordId != -1) {
                updateDuration();
            }
        });
        durationTimer.start();
    }

    private void stopDurationUpdater() {
        if (durationTimer != null && durationTimer.isRunning()) {
            durationTimer.stop();
        }
    }

    /**
     * Process vehicle exit and payment
     */
    private void processExit() {
        if (selectedRecordId == -1) {
            showErrorDialog("Please select a vehicle first");
            return;
        }

        int confirm = showConfirmDialog(
                "Confirm Exit",
                String.format("Process exit for %s?\nAmount: ₹%.2f",
                        selectedVehicleNumber, calculatedAmount)
        );

        if (confirm != JOptionPane.YES_OPTION) return;

        // Disable process button to prevent double-click
        Component[] components = getContentPane().getComponents();
        JPanel mainPanel = (JPanel) components[0];
        JSplitPane splitPane = (JSplitPane) mainPanel.getComponent(1);
        JScrollPane rightScroll = (JScrollPane) splitPane.getRightComponent();
        JPanel rightPanel = (JPanel) rightScroll.getViewport().getView();

        // Find the button panel (last component)
        Component[] rightComps = rightPanel.getComponents();
        JPanel buttonPanel = null;
        for (Component comp : rightComps) {
            if (comp instanceof JPanel && ((JPanel) comp).getComponentCount() == 2) {
                buttonPanel = (JPanel) comp;
                break;
            }
        }

        ModernButton processBtn = null;
        if (buttonPanel != null && buttonPanel.getComponent(0) instanceof ModernButton) {
            processBtn = (ModernButton) buttonPanel.getComponent(0);
            processBtn.setEnabled(false);
            processBtn.setText("PROCESSING...");
        }

        final ModernButton finalProcessBtn = processBtn;

        new Thread(() -> {
            try {
                Connection conn = DatabaseConnection.getInstance().getConnection();
                conn.setAutoCommit(false);

                LocalDateTime exitTime = LocalDateTime.now();
                String paymentMethod = ((String) paymentMethodCombo.getSelectedItem()).substring(2); // Remove emoji

                // 1. Update parking record with exit time and amount
                String updateRecord = "UPDATE parking_records SET exit_time = ?, amount = ?, payment_status = 'PAID' WHERE id = ?";

                try (PreparedStatement pstmt = conn.prepareStatement(updateRecord)) {
                    pstmt.setTimestamp(1, java.sql.Timestamp.valueOf(exitTime));
                    pstmt.setDouble(2, calculatedAmount);
                    pstmt.setInt(3, selectedRecordId);
                    int updated = pstmt.executeUpdate();

                    if (updated == 0) {
                        throw new SQLException("Failed to update parking record");
                    }
                }

                // 2. Insert payment record
                String insertPayment = "INSERT INTO payments (record_id, amount, payment_method, payment_date) VALUES (?, ?, ?, ?)";

                try (PreparedStatement pstmt = conn.prepareStatement(insertPayment)) {
                    pstmt.setInt(1, selectedRecordId);
                    pstmt.setDouble(2, calculatedAmount);
                    pstmt.setString(3, paymentMethod);
                    pstmt.setTimestamp(4, java.sql.Timestamp.valueOf(exitTime));
                    pstmt.executeUpdate();
                }

                // 3. Free up the parking slot
                String updateSlot = "UPDATE parking_slots SET status = 'AVAILABLE' WHERE id = ?";

                try (PreparedStatement pstmt = conn.prepareStatement(updateSlot)) {
                    pstmt.setInt(1, selectedSlotId);
                    int updated = pstmt.executeUpdate();

                    if (updated == 0) {
                        throw new SQLException("Failed to free up parking slot");
                    }
                }

                // 4. Commit transaction
                conn.commit();

                // 5. Log activity
                logActivity("VEHICLE_EXIT",
                        "Vehicle " + selectedVehicleNumber + " exited. Amount: ₹" + calculatedAmount);

                SwingUtilities.invokeLater(() -> {
                    // Show receipt
                    showExitReceipt(exitTime, paymentMethod);

                    // Show success message
                    showSuccessDialog(
                            "✅ Exit processed successfully!\n" +
                                    "Vehicle: " + selectedVehicleNumber + "\n" +
                                    "Amount: ₹" + String.format("%.2f", calculatedAmount) + "\n" +
                                    "Slot " + slotValue.getText() + " is now available."
                    );

                    // Refresh the vehicle list
                    loadParkedVehicles();

                    // Clear selection
                    clearSelection();

                    // Re-enable button
                    if (finalProcessBtn != null) {
                        finalProcessBtn.setEnabled(true);
                        finalProcessBtn.setText("PROCESS EXIT");
                    }
                });

            } catch (SQLException e) {
                e.printStackTrace();

                SwingUtilities.invokeLater(() -> {
                    showErrorDialog("Error processing exit: " + e.getMessage());

                    if (finalProcessBtn != null) {
                        finalProcessBtn.setEnabled(true);
                        finalProcessBtn.setText("PROCESS EXIT");
                    }
                });
            }
        }).start();
    }

    private void showExitReceipt(LocalDateTime exitTime, String paymentMethod) {
        Duration duration = Duration.between(entryTime, exitTime);
        long hours = duration.toHours();
        long minutes = duration.toMinutes() % 60;
        String durationStr = String.format("%d hours %02d minutes", hours, minutes);

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");

        String receipt = String.format(
                        "╔════════════════════════════════════════════╗\n" +
                        "║           PARKING EXIT RECEIPT             ║\n" +
                        "╠════════════════════════════════════════════╣\n" +
                        "║                                            ║\n" +
                        "║  Receipt No:    #%06d                      ║\n" +
                        "║  Date:          %s                         ║\n" +
                        "║                                            ║\n" +
                        "║  Vehicle No:    %s                         ║ \n" +
                        "║  Vehicle Type:  %s                         ║ \n" +
                        "║  Parking Slot:  %s                         ║\n" +
                        "║                                            ║\n" +
                        "║  Entry Time:    %s %s                      ║\n" +
                        "║  Exit Time:     %s %s                      ║\n" +
                        "║  Duration:      %s                         ║ \n" +
                        "║                                            ║\n" +
                        "║  Amount:        ₹%-9.2f                    ║\n" +
                        "║  Payment Mode:  %s                         ║\n" +
                        "║  Processed by:  %s                         ║\n" +
                        "║                                            ║\n" +
                        "╚════════════════════════════════════════════╝\n" +
                        "              THANK YOU!                      ",
                selectedRecordId,
                exitTime.format(dateFormatter),
                selectedVehicleNumber,
                vehicleTypeValue.getText(),
                slotValue.getText(),
                entryTime.format(dateFormatter),
                entryTime.format(timeFormatter),
                exitTime.format(dateFormatter),
                exitTime.format(timeFormatter),
                durationStr,
                calculatedAmount,
                paymentMethod,
                currentUser.getFullName()
        );

        JTextArea receiptArea = new JTextArea(receipt);
        receiptArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        receiptArea.setEditable(false);
        receiptArea.setBackground(Constants.CARD_WHITE);
        receiptArea.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(receiptArea);
        scrollPane.setPreferredSize(new Dimension(600, 500));
        scrollPane.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));

        // Print button
        JPanel receiptPanel = new JPanel(new BorderLayout());
        receiptPanel.add(scrollPane, BorderLayout.CENTER);

        ModernButton printBtn = new ModernButton("🖨️ Print Receipt");
        printBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        printBtn.setFont(Constants.FONT_BUTTON);
        printBtn.addActionListener(e -> {
            try {
                boolean printed = receiptArea.print();
                if (printed) {
                    showSuccessDialog("Receipt sent to printer");
                }
            } catch (Exception ex) {
                showErrorDialog("Print failed: " + ex.getMessage());
            }
        });

        JPanel btnPanel = new JPanel(new FlowLayout());
        btnPanel.setOpaque(false);
        btnPanel.add(printBtn);
        receiptPanel.add(btnPanel, BorderLayout.SOUTH);

        JOptionPane.showMessageDialog(this,
                receiptPanel,
                "Payment Receipt",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void clearSelection() {
        selectedRecordId = -1;
        selectedSlotId = -1;
        selectedVehicleNumber = "";
        selectedVehicleType = "";
        calculatedAmount = 0.0;
        entryTime = null;

        vehicleNumberValue.setText("-");
        vehicleTypeValue.setText("-");
        entryTimeValue.setText("-");
        durationValue.setText("-");
        slotValue.setText("-");
        amountValue.setText("₹0.00");

        vehiclesTable.clearSelection();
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

        } catch (SQLException e) {
            e.printStackTrace();
        }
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
        stopDurationUpdater();
        super.dispose();
    }
}