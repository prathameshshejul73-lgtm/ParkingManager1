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
import java.util.regex.Pattern;

/**
 * Add Vehicle - Entry Form with Vehicle Number Validation
 * FIXES:
 * ✅ Data truncation error fixed
 * ✅ Proper vehicle type mapping to ENUM
 * ✅ Vehicle number format validation
 * ✅ No emojis (uses text only)
 */
public class AddVehicleFrame extends JFrame {

    private User currentUser;

    // Form fields
    private ModernTextField vehicleNumberField;
    private JComboBox<String> vehicleTypeCombo;
    private ModernTextField ownerNameField;
    private ModernTextField ownerPhoneField;
    private JLabel assignedSlotLabel;
    private JLabel availableSlotsLabel;
    private ModernButton submitButton;
    private ModernButton cancelButton;
    private JLabel validationLabel;

    // Selected slot
    private int selectedSlotId = -1;
    private String selectedSlotNumber = "";

    // Vehicle number validation pattern (Indian format)
    private static final Pattern VEHICLE_NUMBER_PATTERN =
            Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z]{1,2}[0-9]{4}$");

    public AddVehicleFrame(User user) {
        this.currentUser = user;
        initializeUI();
        findAvailableSlot();
        updateAvailableSlotsCount();
    }

    private void initializeUI() {
        setTitle("Parking Manager - Add Vehicle");
        setSize(600, 750);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Constants.BACKGROUND_LIGHT);
        mainPanel.setBorder(new EmptyBorder(Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER));

        // Title
        JLabel titleLabel = new JLabel("Add New Vehicle");
        titleLabel.setFont(Constants.FONT_PAGE_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titleLabel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Form panel
        JPanel formPanel = createFormPanel();
        JScrollPane scrollPane = new JScrollPane(formPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        mainPanel.add(scrollPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Constants.CARD_WHITE);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1),
                new EmptyBorder(Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD)
        ));

        // Available slots summary
        JPanel summaryPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        summaryPanel.setOpaque(false);
        summaryPanel.setMaximumSize(new Dimension(500, 60));
        summaryPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.SUCCESS_GREEN, 1, true),
                new EmptyBorder(10, 15, 10, 15)
        ));

        JLabel availableTitle = new JLabel("Available Slots:");
        availableTitle.setFont(Constants.FONT_LABEL);
        availableTitle.setForeground(Constants.TEXT_GRAY);
        summaryPanel.add(availableTitle);

        availableSlotsLabel = new JLabel("0");
        availableSlotsLabel.setFont(new Font("Inter", Font.BOLD, 24));
        availableSlotsLabel.setForeground(Constants.SUCCESS_GREEN);
        summaryPanel.add(availableSlotsLabel);

        formPanel.add(summaryPanel);
        formPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Vehicle Number with Format Hint
        JPanel numberPanel = new JPanel(new BorderLayout(5, 5));
        numberPanel.setOpaque(false);
        numberPanel.setMaximumSize(new Dimension(500, 85));

        JPanel numberLabelPanel = new JPanel(new BorderLayout());
        JLabel numberLabel = new JLabel("Vehicle Number *");
        numberLabel.setFont(Constants.FONT_LABEL);
        numberLabel.setForeground(Constants.TEXT_DARK);
        numberLabelPanel.add(numberLabel, BorderLayout.WEST);

        JLabel formatHint = new JLabel("(e.g., MH20GT2008)");
        formatHint.setFont(Constants.FONT_SMALL);
        formatHint.setForeground(Constants.TEXT_GRAY);
        numberLabelPanel.add(formatHint, BorderLayout.EAST);

        numberPanel.add(numberLabelPanel, BorderLayout.NORTH);

        vehicleNumberField = new ModernTextField();
        vehicleNumberField.setPlaceholder("Enter vehicle number");
        vehicleNumberField.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        vehicleNumberField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { validateVehicleNumber(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { validateVehicleNumber(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { validateVehicleNumber(); }
        });
        numberPanel.add(vehicleNumberField, BorderLayout.CENTER);

        formPanel.add(numberPanel);

        // Validation message
        validationLabel = new JLabel(" ");
        validationLabel.setFont(Constants.FONT_SMALL);
        validationLabel.setForeground(Constants.TEXT_GRAY);
        validationLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(validationLabel);

        formPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Vehicle Type - NO EMOJIS
        JPanel typePanel = new JPanel(new BorderLayout(5, 5));
        typePanel.setOpaque(false);
        typePanel.setMaximumSize(new Dimension(500, 70));

        JLabel typeLabel = new JLabel("Vehicle Type *");
        typeLabel.setFont(Constants.FONT_LABEL);
        typeLabel.setForeground(Constants.TEXT_DARK);
        typePanel.add(typeLabel, BorderLayout.NORTH);

        vehicleTypeCombo = new JComboBox<>(new String[]{
                "Car",
                "Bike",
                "SUV",
                "Truck",
                "Bus",
                "Electric",
                "Mini Truck"
        });
        vehicleTypeCombo.setFont(new Font("Inter", Font.PLAIN, 14));
        vehicleTypeCombo.setBackground(Constants.CARD_WHITE);
        vehicleTypeCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        vehicleTypeCombo.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        typePanel.add(vehicleTypeCombo, BorderLayout.CENTER);

        formPanel.add(typePanel);
        formPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Owner Name
        JPanel ownerPanel = new JPanel(new BorderLayout(5, 5));
        ownerPanel.setOpaque(false);
        ownerPanel.setMaximumSize(new Dimension(500, 70));

        JLabel ownerLabel = new JLabel("Owner Name");
        ownerLabel.setFont(Constants.FONT_LABEL);
        ownerLabel.setForeground(Constants.TEXT_DARK);
        ownerPanel.add(ownerLabel, BorderLayout.NORTH);

        ownerNameField = new ModernTextField();
        ownerNameField.setPlaceholder("Enter owner name");
        ownerNameField.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        ownerPanel.add(ownerNameField, BorderLayout.CENTER);

        formPanel.add(ownerPanel);
        formPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Phone Number
        JPanel phonePanel = new JPanel(new BorderLayout(5, 5));
        phonePanel.setOpaque(false);
        phonePanel.setMaximumSize(new Dimension(500, 70));

        JLabel phoneLabel = new JLabel("Phone Number");
        phoneLabel.setFont(Constants.FONT_LABEL);
        phoneLabel.setForeground(Constants.TEXT_DARK);
        phonePanel.add(phoneLabel, BorderLayout.NORTH);

        ownerPhoneField = new ModernTextField();
        ownerPhoneField.setPlaceholder("Enter 10-digit phone number");
        ownerPhoneField.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        phonePanel.add(ownerPhoneField, BorderLayout.CENTER);

        formPanel.add(phonePanel);
        formPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Assigned Slot
        JPanel slotPanel = new JPanel(new BorderLayout(5, 5));
        slotPanel.setOpaque(false);
        slotPanel.setMaximumSize(new Dimension(500, 70));

        JLabel slotLabel = new JLabel("Assigned Slot");
        slotLabel.setFont(Constants.FONT_LABEL);
        slotLabel.setForeground(Constants.TEXT_DARK);
        slotPanel.add(slotLabel, BorderLayout.NORTH);

        JPanel slotValuePanel = new JPanel(new BorderLayout());
        slotValuePanel.setOpaque(false);

        assignedSlotLabel = new JLabel("Finding available slot...");
        assignedSlotLabel.setFont(new Font("Inter", Font.BOLD, 18));
        assignedSlotLabel.setForeground(Constants.PRIMARY_BLUE);
        slotValuePanel.add(assignedSlotLabel, BorderLayout.WEST);

        JLabel autoLabel = new JLabel("(Auto-assigned)");
        autoLabel.setFont(Constants.FONT_SMALL);
        autoLabel.setForeground(Constants.TEXT_LIGHT);
        slotValuePanel.add(autoLabel, BorderLayout.EAST);

        slotPanel.add(slotValuePanel, BorderLayout.CENTER);

        formPanel.add(slotPanel);
        formPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Staff Info
        JPanel staffPanel = new JPanel(new BorderLayout(5, 5));
        staffPanel.setOpaque(false);
        staffPanel.setMaximumSize(new Dimension(500, 70));
        staffPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1, true),
                new EmptyBorder(10, 15, 10, 15)
        ));

        JLabel staffTitleLabel = new JLabel("Processed by");
        staffTitleLabel.setFont(Constants.FONT_SMALL);
        staffTitleLabel.setForeground(Constants.TEXT_GRAY);
        staffPanel.add(staffTitleLabel, BorderLayout.NORTH);

        JLabel staffNameLabel = new JLabel(currentUser.getFullName() + " (" + currentUser.getRole() + ")");
        staffNameLabel.setFont(Constants.FONT_VALUE);
        staffNameLabel.setForeground(Constants.TEXT_DARK);
        staffPanel.add(staffNameLabel, BorderLayout.CENTER);

        formPanel.add(staffPanel);
        formPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Buttons
        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, Constants.SPACING_BUTTONS, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.setMaximumSize(new Dimension(500, 60));

        submitButton = new ModernButton("PARK VEHICLE");
        submitButton.setBackgroundColor(Constants.SUCCESS_GREEN);
        submitButton.setFont(Constants.FONT_BUTTON);
        submitButton.setEnabled(false); // Disabled until validation passes
        submitButton.addActionListener(e -> saveVehicleEntry());
        buttonPanel.add(submitButton);

        cancelButton = new ModernButton("CANCEL");
        cancelButton.setBackgroundColor(Constants.TEXT_GRAY);
        cancelButton.setFont(Constants.FONT_BUTTON);
        cancelButton.addActionListener(e -> dispose());
        buttonPanel.add(cancelButton);

        formPanel.add(buttonPanel);

        return formPanel;
    }

    private void validateVehicleNumber() {
        String vehicleNumber = vehicleNumberField.getText().trim().toUpperCase();

        if (vehicleNumber.isEmpty()) {
            validationLabel.setText(" ");
            submitButton.setEnabled(false);
            return;
        }

        if (VEHICLE_NUMBER_PATTERN.matcher(vehicleNumber).matches()) {
            validationLabel.setText("✓ Valid format");
            validationLabel.setForeground(Constants.SUCCESS_GREEN);
            submitButton.setEnabled(true);
        } else {
            validationLabel.setText("✗ Invalid format. Use format: MH20GT2008");
            validationLabel.setForeground(Constants.ERROR_RED);
            submitButton.setEnabled(false);
        }
    }

    private void updateAvailableSlotsCount() {
        String query = "SELECT COUNT(*) as count FROM parking_slots WHERE status = 'AVAILABLE'";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            if (rs.next()) {
                int count = rs.getInt("count");
                availableSlotsLabel.setText(String.valueOf(count));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void findAvailableSlot() {
        String query = "SELECT id, slot_number FROM parking_slots WHERE status = 'AVAILABLE' ORDER BY slot_number LIMIT 1";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            if (rs.next()) {
                selectedSlotId = rs.getInt("id");
                selectedSlotNumber = rs.getString("slot_number");
                assignedSlotLabel.setText(selectedSlotNumber);
                assignedSlotLabel.setForeground(Constants.SUCCESS_GREEN);
            } else {
                assignedSlotLabel.setText("NO SLOTS AVAILABLE!");
                assignedSlotLabel.setForeground(Constants.ERROR_RED);
                submitButton.setEnabled(false);
            }

        } catch (Exception e) {
            e.printStackTrace();
            assignedSlotLabel.setText("Error finding slot");
            assignedSlotLabel.setForeground(Constants.ERROR_RED);
        }
    }

    private void saveVehicleEntry() {
        String vehicleNumber = vehicleNumberField.getText().trim().toUpperCase();

        // Validate format again before saving
        if (!VEHICLE_NUMBER_PATTERN.matcher(vehicleNumber).matches()) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a valid vehicle number (e.g., MH20GT2008)",
                    "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (selectedSlotId == -1) {
            JOptionPane.showMessageDialog(this,
                    "No available parking slot",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (isVehicleAlreadyParked(vehicleNumber)) {
            JOptionPane.showMessageDialog(this,
                    "Vehicle " + vehicleNumber + " is already parked!",
                    "Duplicate Entry",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        submitButton.setEnabled(false);
        submitButton.setText("SAVING...");

        final String finalVehicleNumber = vehicleNumber;
        final int finalSlotId = selectedSlotId;
        final String finalSlotNumber = selectedSlotNumber;

        // FIXED: Properly map vehicle type to database ENUM values
        String selectedType = (String) vehicleTypeCombo.getSelectedItem();
        String finalVehicleType;

        // Map display text to database ENUM values
        if (selectedType.contains("Car")) {
            finalVehicleType = "CAR";
        } else if (selectedType.contains("Bike")) {
            finalVehicleType = "BIKE";
        } else if (selectedType.contains("SUV")) {
            finalVehicleType = "SUV";
        } else if (selectedType.contains("Truck")) {
            finalVehicleType = "TRUCK";
        } else if (selectedType.contains("Bus")) {
            finalVehicleType = "BUS";
        } else if (selectedType.contains("Electric")) {
            finalVehicleType = "ELECTRIC";
        } else if (selectedType.contains("Mini")) {
            finalVehicleType = "MINI_TRUCK";
        } else {
            finalVehicleType = "CAR"; // Default
        }

        final String finalOwnerName = ownerNameField.getText().trim();
        final String finalOwnerPhone = ownerPhoneField.getText().trim();
        final User finalCurrentUser = this.currentUser;
        final AddVehicleFrame thisFrame = this;

        new Thread(() -> {
            try {
                Connection conn = DatabaseConnection.getInstance().getConnection();
                conn.setAutoCommit(false);

                String insertQuery = "INSERT INTO parking_records " +
                        "(vehicle_number, vehicle_type, entry_time, slot_id, staff_id, owner_name, owner_phone, payment_status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, 'UNPAID')";

                try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                    pstmt.setString(1, finalVehicleNumber);
                    pstmt.setString(2, finalVehicleType); // Now using correct ENUM value
                    pstmt.setTimestamp(3, java.sql.Timestamp.valueOf(LocalDateTime.now()));
                    pstmt.setInt(4, finalSlotId);
                    pstmt.setInt(5, finalCurrentUser.getId());
                    pstmt.setString(6, finalOwnerName.isEmpty() ? null : finalOwnerName);
                    pstmt.setString(7, finalOwnerPhone.isEmpty() ? null : finalOwnerPhone);
                    pstmt.executeUpdate();
                }

                String updateSlot = "UPDATE parking_slots SET status = 'OCCUPIED' WHERE id = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSlot)) {
                    updateStmt.setInt(1, finalSlotId);
                    updateStmt.executeUpdate();
                }

                conn.commit();

                SwingUtilities.invokeLater(() -> {
                    showEntryReceipt(finalVehicleNumber, finalVehicleType, finalOwnerName, finalOwnerPhone, finalSlotNumber);

                    JOptionPane.showMessageDialog(thisFrame,
                            "✓ Vehicle " + finalVehicleNumber + " parked at slot " + finalSlotNumber,
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);

                    thisFrame.dispose();
                });

            } catch (Exception e) {
                e.printStackTrace();

                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(thisFrame,
                            "Error saving: " + e.getMessage(),
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE);

                    submitButton.setEnabled(true);
                    submitButton.setText("PARK VEHICLE");
                });
            }
        }).start();
    }

    private void showEntryReceipt(String vehicleNumber, String vehicleType,
                                  String ownerName, String ownerPhone, String slotNumber) {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        String receipt = "════════════════════════════════════\n" +
                "      PARKING ENTRY RECEIPT         \n" +
                "════════════════════════════════════\n\n" +
                "  Vehicle No:   " + vehicleNumber + "\n" +
                "  Vehicle Type: " + vehicleType + "\n" +
                "  Parking Slot: " + slotNumber + "\n" +
                "  Entry Time:   " + now.format(formatter) + "\n" +
                "  Owner Name:   " + (ownerName.isEmpty() ? "-" : ownerName) + "\n" +
                "  Phone:        " + (ownerPhone.isEmpty() ? "-" : ownerPhone) + "\n" +
                "  Staff:        " + currentUser.getFullName() + "\n\n" +
                "════════════════════════════════════\n" +
                "        KEEP THIS SLIP SAFE           ";

        JTextArea receiptArea = new JTextArea(receipt);
        receiptArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        receiptArea.setEditable(false);
        receiptArea.setBackground(Constants.CARD_WHITE);

        JOptionPane.showMessageDialog(this,
                new JScrollPane(receiptArea),
                "Entry Receipt",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean isVehicleAlreadyParked(String vehicleNumber) {
        String query = "SELECT id FROM parking_records WHERE vehicle_number = ? AND exit_time IS NULL";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, vehicleNumber);
            ResultSet rs = pstmt.executeQuery();

            return rs.next();

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}