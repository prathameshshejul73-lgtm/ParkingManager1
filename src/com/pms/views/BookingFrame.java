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
import java.awt.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Vector;
import java.util.regex.Pattern;

/**
 * Booking Management System - WITH PROPER ALIGNMENT
 */
public class BookingFrame extends JFrame {

    private User currentUser;

    // UI Components
    private JTabbedPane tabbedPane;
    private JTable bookingsTable;
    private DefaultTableModel tableModel;
    private ModernTextField searchField;
    private JComboBox<String> statusFilterCombo;
    private JLabel totalBookingsLabel;

    // New Booking Form
    private ModernTextField customerNameField;
    private ModernTextField customerPhoneField;
    private ModernTextField customerEmailField;
    private ModernTextField vehicleNumberField;
    private JComboBox<String> vehicleTypeCombo;
    private JComboBox<String> spotTypeCombo;
    private JSpinner startDateSpinner;
    private JSpinner endDateSpinner;
    private JSpinner startTimeSpinner;
    private JSpinner endTimeSpinner;
    private JLabel estimatedAmountLabel;
    private JLabel availableSpotsLabel;

    // Booking Details
    private JLabel bookingIdLabel;
    private JLabel bookingStatusLabel;
    private JLabel bookingCustomerLabel;
    private JLabel bookingVehicleLabel;
    private JLabel bookingSpotLabel;
    private JLabel bookingStartLabel;
    private JLabel bookingEndLabel;
    private JLabel bookingAmountLabel;

    // Timer for auto-refresh
    private Timer refreshTimer;

    // Vehicle number validation pattern
    private static final Pattern VEHICLE_NUMBER_PATTERN =
            Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z]{1,2}[0-9]{4}$");

    public BookingFrame(User user) {
        this.currentUser = user;
        initializeUI();
        loadBookings();
        updateAvailableSpots();
        startAutoRefresh();
    }

    private void initializeUI() {
        setTitle("Parking Manager - Booking System");
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Constants.BACKGROUND_LIGHT);
        mainPanel.setBorder(new EmptyBorder(Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER));

        JLabel titleLabel = new JLabel("Booking System");
        titleLabel.setFont(Constants.FONT_PAGE_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titleLabel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(Constants.FONT_LABEL);
        tabbedPane.setBackground(Constants.CARD_WHITE);
        tabbedPane.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));

        tabbedPane.addTab("All Bookings", createBookingsPanel());
        tabbedPane.addTab("New Booking", createNewBookingPanel());

        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JPanel createBookingsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(new EmptyBorder(Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD));

        // Top controls
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, Constants.SPACING_BUTTONS, 0));
        filterPanel.setOpaque(false);

        filterPanel.add(new JLabel("Search:"));
        searchField = new ModernTextField(15);
        searchField.setPlaceholder("Booking ID, Customer, Vehicle...");
        searchField.setPreferredSize(new Dimension(200, Constants.INPUT_HEIGHT));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterBookings(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterBookings(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterBookings(); }
        });
        filterPanel.add(searchField);

        filterPanel.add(new JLabel("Status:"));
        statusFilterCombo = new JComboBox<>(new String[]{"All", "Active", "Completed", "Cancelled"});
        statusFilterCombo.setFont(Constants.FONT_VALUE);
        statusFilterCombo.setPreferredSize(new Dimension(120, Constants.INPUT_HEIGHT));
        statusFilterCombo.addActionListener(e -> filterBookings());
        filterPanel.add(statusFilterCombo);

        ModernButton refreshBtn = new ModernButton("Refresh");
        refreshBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        refreshBtn.addActionListener(e -> loadBookings());
        filterPanel.add(refreshBtn);

        topPanel.add(filterPanel, BorderLayout.WEST);

        totalBookingsLabel = new JLabel("Total Bookings: 0");
        totalBookingsLabel.setFont(Constants.FONT_LABEL);
        totalBookingsLabel.setForeground(Constants.TEXT_GRAY);
        topPanel.add(totalBookingsLabel, BorderLayout.EAST);

        panel.add(topPanel, BorderLayout.NORTH);

        // Table
        String[] columns = {"ID", "Customer", "Vehicle", "Spot", "Start Date", "End Date", "Status", "Amount"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        bookingsTable = new JTable(tableModel);
        bookingsTable.setFont(Constants.FONT_VALUE);
        bookingsTable.setRowHeight(35);
        bookingsTable.setShowGrid(true);
        bookingsTable.setGridColor(Constants.BORDER_GRAY);
        bookingsTable.setSelectionBackground(new Color(64, 128, 255, 50));

        // Status cell renderer
        bookingsTable.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                String status = value.toString();
                if ("Active".equals(status)) {
                    setForeground(Constants.SUCCESS_GREEN);
                } else if ("Completed".equals(status)) {
                    setForeground(Constants.PRIMARY_BLUE);
                } else if ("Cancelled".equals(status)) {
                    setForeground(Constants.ERROR_RED);
                }
                return c;
            }
        });

        JTableHeader header = bookingsTable.getTableHeader();
        header.setFont(Constants.FONT_LABEL);
        header.setBackground(Constants.PRIMARY_BLUE);
        header.setForeground(Color.WHITE);

        bookingsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && bookingsTable.getSelectedRow() != -1) {
                showBookingDetails();
            }
        });

        JScrollPane tableScroll = new JScrollPane(bookingsTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));
        tableScroll.getViewport().setBackground(Constants.CARD_WHITE);
        tableScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        panel.add(tableScroll, BorderLayout.CENTER);

        // Booking details panel
        panel.add(createBookingDetailsPanel(), BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createBookingDetailsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(248, 249, 250));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1),
                new EmptyBorder(15, 15, 15, 15)
        ));

        JLabel titleLabel = new JLabel("Booking Details");
        titleLabel.setFont(Constants.FONT_SUBSECTION);
        titleLabel.setForeground(Constants.TEXT_DARK);
        panel.add(titleLabel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        JPanel detailsGrid = new JPanel(new GridLayout(3, 3, Constants.SPACING_GRID, Constants.SPACING_LABEL_FIELD));
        detailsGrid.setOpaque(false);

        detailsGrid.add(createDetailLabel("Booking ID:"));
        bookingIdLabel = createDetailValue("-");
        detailsGrid.add(bookingIdLabel);

        detailsGrid.add(createDetailLabel("Status:"));
        bookingStatusLabel = createDetailValue("-");
        detailsGrid.add(bookingStatusLabel);

        detailsGrid.add(createDetailLabel("Customer:"));
        bookingCustomerLabel = createDetailValue("-");
        detailsGrid.add(bookingCustomerLabel);

        detailsGrid.add(createDetailLabel("Vehicle:"));
        bookingVehicleLabel = createDetailValue("-");
        detailsGrid.add(bookingVehicleLabel);

        detailsGrid.add(createDetailLabel("Spot:"));
        bookingSpotLabel = createDetailValue("-");
        detailsGrid.add(bookingSpotLabel);

        detailsGrid.add(createDetailLabel("Amount:"));
        bookingAmountLabel = createDetailValue("-");
        detailsGrid.add(bookingAmountLabel);

        detailsGrid.add(createDetailLabel("Start:"));
        bookingStartLabel = createDetailValue("-");
        detailsGrid.add(bookingStartLabel);

        detailsGrid.add(createDetailLabel("End:"));
        bookingEndLabel = createDetailValue("-");
        detailsGrid.add(bookingEndLabel);

        panel.add(detailsGrid);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, Constants.SPACING_BUTTONS, 0));
        actionPanel.setOpaque(false);

        ModernButton checkInBtn = new ModernButton("Check In");
        checkInBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        checkInBtn.addActionListener(e -> checkInBooking());
        actionPanel.add(checkInBtn);

        ModernButton cancelBtn = new ModernButton("Cancel Booking");
        cancelBtn.setBackgroundColor(Constants.ERROR_RED);
        cancelBtn.addActionListener(e -> cancelBooking());
        actionPanel.add(cancelBtn);

        panel.add(actionPanel);

        return panel;
    }

    private JLabel createDetailLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Constants.FONT_LABEL);
        label.setForeground(Constants.TEXT_GRAY);
        return label;
    }

    private JLabel createDetailValue(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Constants.FONT_VALUE);
        label.setForeground(Constants.TEXT_DARK);
        return label;
    }

    private JPanel createNewBookingPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(new EmptyBorder(Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD));

        // Create a wrapper panel with proper left alignment
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(Constants.CARD_WHITE);
        contentPanel.setBorder(new EmptyBorder(0, 20, 0, 20)); // Left padding for alignment

        // Available spots summary (centered)
        JPanel summaryPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        summaryPanel.setOpaque(false);
        summaryPanel.setMaximumSize(new Dimension(600, 60));
        summaryPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.SUCCESS_GREEN, 1, true),
                new EmptyBorder(10, 15, 10, 15)
        ));

        JLabel availableTitle = new JLabel("Available Spots:");
        availableTitle.setFont(Constants.FONT_LABEL);
        availableTitle.setForeground(Constants.TEXT_GRAY);
        summaryPanel.add(availableTitle);

        availableSpotsLabel = new JLabel("0");
        availableSpotsLabel.setFont(new Font("Inter", Font.BOLD, 24));
        availableSpotsLabel.setForeground(Constants.SUCCESS_GREEN);
        summaryPanel.add(availableSpotsLabel);

        contentPanel.add(summaryPanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== CUSTOMER INFORMATION SECTION =====
        contentPanel.add(createLeftAlignedSectionTitle("Customer Information"));

        // Customer Name - LEFT ALIGNED
        contentPanel.add(createLeftAlignedFieldPanel("Customer Name *", customerNameField = new ModernTextField()));
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Phone Number - LEFT ALIGNED
        contentPanel.add(createLeftAlignedFieldPanel("Phone Number *", customerPhoneField = new ModernTextField()));
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Email - LEFT ALIGNED
        contentPanel.add(createLeftAlignedFieldPanel("Email", customerEmailField = new ModernTextField()));
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== VEHICLE INFORMATION SECTION =====
        contentPanel.add(createLeftAlignedSectionTitle("Vehicle Information"));

        // Vehicle Number - LEFT ALIGNED
        contentPanel.add(createLeftAlignedFieldPanel("Vehicle Number *", vehicleNumberField = new ModernTextField()));
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Vehicle Type - LEFT ALIGNED
        JPanel typePanel = new JPanel(new BorderLayout(5, 5));
        typePanel.setOpaque(false);
        typePanel.setMaximumSize(new Dimension(500, 70));
        typePanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel typeLabel = new JLabel("Vehicle Type *");
        typeLabel.setFont(Constants.FONT_LABEL);
        typeLabel.setForeground(Constants.TEXT_DARK);
        typePanel.add(typeLabel, BorderLayout.NORTH);

        vehicleTypeCombo = new JComboBox<>(new String[]{"Car", "Bike", "SUV", "Truck", "Bus", "Electric"});
        vehicleTypeCombo.setFont(Constants.FONT_VALUE);
        vehicleTypeCombo.setBackground(Constants.CARD_WHITE);
        vehicleTypeCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        vehicleTypeCombo.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        typePanel.add(vehicleTypeCombo, BorderLayout.CENTER);

        contentPanel.add(typePanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // ===== BOOKING DETAILS SECTION =====
        contentPanel.add(createLeftAlignedSectionTitle("Booking Details"));

        // Spot Type - LEFT ALIGNED
        JPanel spotTypePanel = new JPanel(new BorderLayout(5, 5));
        spotTypePanel.setOpaque(false);
        spotTypePanel.setMaximumSize(new Dimension(500, 70));
        spotTypePanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel spotTypeLabel = new JLabel("Spot Type");
        spotTypeLabel.setFont(Constants.FONT_LABEL);
        spotTypeLabel.setForeground(Constants.TEXT_DARK);
        spotTypePanel.add(spotTypeLabel, BorderLayout.NORTH);

        spotTypeCombo = new JComboBox<>(new String[]{"Regular", "VIP", "Handicap", "Electric"});
        spotTypeCombo.setFont(Constants.FONT_VALUE);
        spotTypeCombo.setBackground(Constants.CARD_WHITE);
        spotTypeCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        spotTypeCombo.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        spotTypeCombo.addActionListener(e -> updateAvailableSpots());
        spotTypePanel.add(spotTypeCombo, BorderLayout.CENTER);

        contentPanel.add(spotTypePanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Date and Time Panel - LEFT ALIGNED
        JPanel dateTimeContainer = new JPanel();
        dateTimeContainer.setLayout(new BoxLayout(dateTimeContainer, BoxLayout.Y_AXIS));
        dateTimeContainer.setOpaque(false);
        dateTimeContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        dateTimeContainer.setMaximumSize(new Dimension(500, 200));

        // Date row
        JPanel dateRow = new JPanel(new GridLayout(1, 2, Constants.SPACING_GRID, 0));
        dateRow.setOpaque(false);
        dateRow.setMaximumSize(new Dimension(500, 70));

        // Start Date
        JPanel startDatePanel = new JPanel(new BorderLayout(5, 5));
        startDatePanel.setOpaque(false);

        JLabel startDateLabel = new JLabel("Start Date");
        startDateLabel.setFont(Constants.FONT_LABEL);
        startDateLabel.setForeground(Constants.TEXT_GRAY);
        startDatePanel.add(startDateLabel, BorderLayout.NORTH);

        SpinnerDateModel startModel = new SpinnerDateModel();
        startDateSpinner = new JSpinner(startModel);
        startDateSpinner.setEditor(new JSpinner.DateEditor(startDateSpinner, "yyyy-MM-dd"));
        startDateSpinner.setFont(Constants.FONT_VALUE);
        startDatePanel.add(startDateSpinner, BorderLayout.CENTER);
        dateRow.add(startDatePanel);

        // End Date
        JPanel endDatePanel = new JPanel(new BorderLayout(5, 5));
        endDatePanel.setOpaque(false);

        JLabel endDateLabel = new JLabel("End Date");
        endDateLabel.setFont(Constants.FONT_LABEL);
        endDateLabel.setForeground(Constants.TEXT_GRAY);
        endDatePanel.add(endDateLabel, BorderLayout.NORTH);

        SpinnerDateModel endModel = new SpinnerDateModel();
        endDateSpinner = new JSpinner(endModel);
        endDateSpinner.setEditor(new JSpinner.DateEditor(endDateSpinner, "yyyy-MM-dd"));
        endDateSpinner.setFont(Constants.FONT_VALUE);
        endDatePanel.add(endDateSpinner, BorderLayout.CENTER);
        dateRow.add(endDatePanel);

        dateTimeContainer.add(dateRow);
        dateTimeContainer.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Time row
        JPanel timeRow = new JPanel(new GridLayout(1, 2, Constants.SPACING_GRID, 0));
        timeRow.setOpaque(false);
        timeRow.setMaximumSize(new Dimension(500, 70));

        // Start Time
        JPanel startTimePanel = new JPanel(new BorderLayout(5, 5));
        startTimePanel.setOpaque(false);

        JLabel startTimeLabel = new JLabel("Start Time");
        startTimeLabel.setFont(Constants.FONT_LABEL);
        startTimeLabel.setForeground(Constants.TEXT_GRAY);
        startTimePanel.add(startTimeLabel, BorderLayout.NORTH);

        SpinnerDateModel startTimeModel = new SpinnerDateModel();
        startTimeSpinner = new JSpinner(startTimeModel);
        startTimeSpinner.setEditor(new JSpinner.DateEditor(startTimeSpinner, "HH:mm"));
        startTimeSpinner.setFont(Constants.FONT_VALUE);
        startTimePanel.add(startTimeSpinner, BorderLayout.CENTER);
        timeRow.add(startTimePanel);

        // End Time
        JPanel endTimePanel = new JPanel(new BorderLayout(5, 5));
        endTimePanel.setOpaque(false);

        JLabel endTimeLabel = new JLabel("End Time");
        endTimeLabel.setFont(Constants.FONT_LABEL);
        endTimeLabel.setForeground(Constants.TEXT_GRAY);
        endTimePanel.add(endTimeLabel, BorderLayout.NORTH);

        SpinnerDateModel endTimeModel = new SpinnerDateModel();
        endTimeSpinner = new JSpinner(endTimeModel);
        endTimeSpinner.setEditor(new JSpinner.DateEditor(endTimeSpinner, "HH:mm"));
        endTimeSpinner.setFont(Constants.FONT_VALUE);
        endTimePanel.add(endTimeSpinner, BorderLayout.CENTER);
        timeRow.add(endTimePanel);

        dateTimeContainer.add(timeRow);

        contentPanel.add(dateTimeContainer);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Estimated Amount - LEFT ALIGNED
        JPanel amountPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        amountPanel.setOpaque(false);
        amountPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel estLabel = new JLabel("Estimated Amount: ");
        estLabel.setFont(Constants.FONT_LABEL);
        estLabel.setForeground(Constants.TEXT_GRAY);
        amountPanel.add(estLabel);

        estimatedAmountLabel = new JLabel("₹0.00");
        estimatedAmountLabel.setFont(new Font("Inter", Font.BOLD, 24));
        estimatedAmountLabel.setForeground(Constants.SUCCESS_GREEN);
        amountPanel.add(estimatedAmountLabel);

        contentPanel.add(amountPanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Submit button - LEFT ALIGNED
        ModernButton submitBtn = new ModernButton("Create Booking");
        submitBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        submitBtn.setFont(Constants.FONT_BUTTON);
        submitBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitBtn.setMaximumSize(new Dimension(300, 50));
        submitBtn.addActionListener(e -> createBooking());
        contentPanel.add(submitBtn);

        // Add content panel to scroll pane
        JScrollPane scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createLeftAlignedSectionTitle(String title) {
        JLabel label = new JLabel(title);
        label.setFont(Constants.FONT_SECTION_TITLE);
        label.setForeground(Constants.TEXT_DARK);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setOpaque(false);
        panel.add(label);
        return panel;
    }

    private JPanel createLeftAlignedFieldPanel(String label, ModernTextField field) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(500, 70));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel jlabel = new JLabel(label);
        jlabel.setFont(Constants.FONT_LABEL);
        jlabel.setForeground(Constants.TEXT_DARK);
        panel.add(jlabel, BorderLayout.NORTH);

        field.setPlaceholder("Enter " + label.toLowerCase().replace("*", "").trim());
        field.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        panel.add(field, BorderLayout.CENTER);

        return panel;
    }

    private void loadBookings() {
        tableModel.setRowCount(0);

        String query = "SELECT id, customer_name, vehicle_number, spot_number, " +
                "DATE(start_datetime) as start_date, DATE(end_datetime) as end_date, " +
                "status, amount " +
                "FROM bookings ORDER BY start_datetime DESC LIMIT 1000";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            int count = 0;
            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add("BK" + String.format("%05d", rs.getInt("id")));
                row.add(rs.getString("customer_name"));
                row.add(rs.getString("vehicle_number"));
                row.add(rs.getString("spot_number") != null ? rs.getString("spot_number") : "TBD");
                row.add(rs.getString("start_date"));
                row.add(rs.getString("end_date"));
                row.add(rs.getString("status"));
                row.add(String.format("₹%.2f", rs.getDouble("amount")));

                tableModel.addRow(row);
                count++;
            }

            totalBookingsLabel.setText("Total Bookings: " + count);

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading bookings: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void filterBookings() {
        String searchText = searchField.getText().toLowerCase();
        String statusFilter = (String) statusFilterCombo.getSelectedItem();

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            boolean matches = true;

            if (!searchText.isEmpty()) {
                String id = tableModel.getValueAt(i, 0).toString().toLowerCase();
                String customer = tableModel.getValueAt(i, 1).toString().toLowerCase();
                String vehicle = tableModel.getValueAt(i, 2).toString().toLowerCase();
                matches = id.contains(searchText) || customer.contains(searchText) || vehicle.contains(searchText);
            }

            if (matches && !"All".equals(statusFilter)) {
                String status = tableModel.getValueAt(i, 6).toString();
                matches = status.equals(statusFilter);
            }

            // In production, use RowFilter - this is simplified
        }
    }

    private void showBookingDetails() {
        int selectedRow = bookingsTable.getSelectedRow();
        if (selectedRow < 0) return;

        bookingIdLabel.setText(tableModel.getValueAt(selectedRow, 0).toString());
        bookingCustomerLabel.setText(tableModel.getValueAt(selectedRow, 1).toString());
        bookingVehicleLabel.setText(tableModel.getValueAt(selectedRow, 2).toString());
        bookingSpotLabel.setText(tableModel.getValueAt(selectedRow, 3).toString());
        bookingStartLabel.setText(tableModel.getValueAt(selectedRow, 4).toString());
        bookingEndLabel.setText(tableModel.getValueAt(selectedRow, 5).toString());
        bookingStatusLabel.setText(tableModel.getValueAt(selectedRow, 6).toString());
        bookingAmountLabel.setText(tableModel.getValueAt(selectedRow, 7).toString());

        String status = tableModel.getValueAt(selectedRow, 6).toString();
        if ("Active".equals(status)) {
            bookingStatusLabel.setForeground(Constants.SUCCESS_GREEN);
        } else if ("Completed".equals(status)) {
            bookingStatusLabel.setForeground(Constants.PRIMARY_BLUE);
        } else if ("Cancelled".equals(status)) {
            bookingStatusLabel.setForeground(Constants.ERROR_RED);
        }
    }

    private void updateAvailableSpots() {
        String spotType = (String) spotTypeCombo.getSelectedItem();

        String query = "SELECT COUNT(*) as count FROM parking_slots WHERE status = 'AVAILABLE' AND spot_type = ?";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, spotType.toUpperCase());
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                int count = rs.getInt("count");
                availableSpotsLabel.setText(String.valueOf(count));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private double calculateEstimatedAmount() {
        try {
            String vehicleType = (String) vehicleTypeCombo.getSelectedItem();

            java.util.Date startDate = (java.util.Date) startDateSpinner.getValue();
            java.util.Date endDate = (java.util.Date) endDateSpinner.getValue();
            java.util.Date startTime = (java.util.Date) startTimeSpinner.getValue();
            java.util.Date endTime = (java.util.Date) endTimeSpinner.getValue();

            long days = (endDate.getTime() - startDate.getTime()) / (1000 * 60 * 60 * 24);
            if (days < 0) days = 0;

            long hours = (endTime.getTime() - startTime.getTime()) / (1000 * 60 * 60);
            if (hours < 0) hours = 0;

            double rate = getRateForVehicleType(vehicleType);
            return (days * 24 + hours) * rate;

        } catch (Exception e) {
            return 0;
        }
    }

    private double getRateForVehicleType(String vehicleType) {
        String query = "SELECT bike_rate, car_rate, truck_rate FROM settings WHERE id = 1";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            if (rs.next()) {
                switch (vehicleType) {
                    case "Bike": return rs.getDouble("bike_rate");
                    case "Truck": return rs.getDouble("truck_rate");
                    default: return rs.getDouble("car_rate");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 10.0;
    }

    private void createBooking() {
        // Validate required fields
        if (customerNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Customer name is required", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (customerPhoneField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Phone number is required", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String vehicleNumber = vehicleNumberField.getText().trim().toUpperCase();
        if (!VEHICLE_NUMBER_PATTERN.matcher(vehicleNumber).matches()) {
            JOptionPane.showMessageDialog(this, "Invalid vehicle number format (e.g., MH20GT2008)",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        double amount = calculateEstimatedAmount();

        String query = "INSERT INTO bookings " +
                "(customer_name, customer_phone, customer_email, vehicle_number, vehicle_type, " +
                "spot_type, start_datetime, end_datetime, amount, status, created_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'Active', ?)";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            java.util.Date startDate = (java.util.Date) startDateSpinner.getValue();
            java.util.Date endDate = (java.util.Date) endDateSpinner.getValue();
            java.util.Date startTime = (java.util.Date) startTimeSpinner.getValue();
            java.util.Date endTime = (java.util.Date) endTimeSpinner.getValue();

            LocalDateTime startDateTime = LocalDateTime.of(
                    startDate.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
                    startTime.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalTime()
            );

            LocalDateTime endDateTime = LocalDateTime.of(
                    endDate.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
                    endTime.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalTime()
            );

            pstmt.setString(1, customerNameField.getText().trim());
            pstmt.setString(2, customerPhoneField.getText().trim());
            pstmt.setString(3, customerEmailField.getText().trim().isEmpty() ? null : customerEmailField.getText().trim());
            pstmt.setString(4, vehicleNumber);
            pstmt.setString(5, (String) vehicleTypeCombo.getSelectedItem());
            pstmt.setString(6, (String) spotTypeCombo.getSelectedItem());
            pstmt.setTimestamp(7, java.sql.Timestamp.valueOf(startDateTime));
            pstmt.setTimestamp(8, java.sql.Timestamp.valueOf(endDateTime));
            pstmt.setDouble(9, amount);
            pstmt.setInt(10, currentUser.getId());

            pstmt.executeUpdate();

            logActivity("CREATE_BOOKING", "Created booking for " + customerNameField.getText().trim());

            JOptionPane.showMessageDialog(this, "Booking created successfully!", "Success",
                    JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            loadBookings();
            tabbedPane.setSelectedIndex(0);

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error creating booking: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        customerNameField.setText("");
        customerPhoneField.setText("");
        customerEmailField.setText("");
        vehicleNumberField.setText("");
        vehicleTypeCombo.setSelectedIndex(0);
        spotTypeCombo.setSelectedIndex(0);
        startDateSpinner.setValue(new java.util.Date());
        endDateSpinner.setValue(new java.util.Date());
        startTimeSpinner.setValue(new java.util.Date());
        endTimeSpinner.setValue(new java.util.Date());
        estimatedAmountLabel.setText("₹0.00");
    }

    private void checkInBooking() {
        if (bookingIdLabel.getText().equals("-")) {
            JOptionPane.showMessageDialog(this, "Please select a booking first", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, "Check in this booking?", "Confirm",
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            String bookingId = bookingIdLabel.getText().replace("BK", "");

            String query = "UPDATE bookings SET status = 'Completed' WHERE id = ?";

            try (Connection conn = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {

                pstmt.setInt(1, Integer.parseInt(bookingId));
                pstmt.executeUpdate();

                logActivity("BOOKING_CHECKIN", "Checked in booking: " + bookingIdLabel.getText());

                JOptionPane.showMessageDialog(this, "Booking checked in successfully!", "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadBookings();

            } catch (SQLException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error checking in: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void cancelBooking() {
        if (bookingIdLabel.getText().equals("-")) {
            JOptionPane.showMessageDialog(this, "Please select a booking first", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, "Cancel this booking?", "Confirm",
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            String bookingId = bookingIdLabel.getText().replace("BK", "");

            String query = "UPDATE bookings SET status = 'Cancelled' WHERE id = ?";

            try (Connection conn = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {

                pstmt.setInt(1, Integer.parseInt(bookingId));
                pstmt.executeUpdate();

                logActivity("BOOKING_CANCEL", "Cancelled booking: " + bookingIdLabel.getText());

                JOptionPane.showMessageDialog(this, "Booking cancelled successfully!", "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                loadBookings();

            } catch (SQLException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error cancelling: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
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

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void startAutoRefresh() {
        refreshTimer = new Timer(60000, e -> {
            if (tabbedPane.getSelectedIndex() == 0) {
                loadBookings();
            }
        });
        refreshTimer.start();
    }

    @Override
    public void dispose() {
        if (refreshTimer != null && refreshTimer.isRunning()) {
            refreshTimer.stop();
        }
        super.dispose();
    }
}