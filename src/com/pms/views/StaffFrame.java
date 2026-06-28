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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Vector;


public class StaffFrame extends JFrame {

    private User currentUser;

    // UI Components
    private JTable staffTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> tableSorter;
    private ModernTextField searchField;

    // Form fields
    private ModernTextField usernameField;
    private JPasswordField passwordField;
    private ModernTextField fullNameField;
    private ModernTextField emailField;
    private JComboBox<User.Role> roleCombo;
    private JCheckBox activeCheckBox;

    // Buttons
    private ModernButton addBtn;
    private ModernButton updateBtn;
    private ModernButton deleteBtn;
    private ModernButton clearBtn;

    // Selected staff
    private int selectedStaffId = -1;

    public StaffFrame(User user) {
        this.currentUser = user;

        // Check if user is Admin
        if (!currentUser.isAdmin()) {
            JOptionPane.showMessageDialog(this,
                    "Access Denied\nOnly Administrators can access Staff Management.",
                    "Permission Denied",
                    JOptionPane.ERROR_MESSAGE);
            dispose();
            return;
        }

        initializeUI();
        loadStaffData();
    }

    private void initializeUI() {
        setTitle("Parking Manager - Staff Management");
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
        JLabel titleLabel = new JLabel(" Staff Management");
        titleLabel.setFont(Constants.FONT_PAGE_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titleLabel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Split pane
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.6);
        splitPane.setBorder(null);
        splitPane.setDividerSize(10);

        // Left panel - Staff list (scrollable)
        JPanel leftPanel = createListPanel();
        JScrollPane leftScroll = createScrollPane(leftPanel);
        leftScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        splitPane.setLeftComponent(leftScroll);

        // Right panel - Staff form (scrollable)
        JPanel rightPanel = createFormPanel();
        JScrollPane rightScroll = createScrollPane(rightPanel);
        rightScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        splitPane.setRightComponent(rightScroll);

        mainPanel.add(splitPane, BorderLayout.CENTER);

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

    private JPanel createListPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1),
                new EmptyBorder(Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD,
                        Constants.SPACING_CARD)
        ));

        // Section title
        JLabel sectionTitle = new JLabel("Staff Members");
        sectionTitle.setFont(Constants.FONT_SECTION_TITLE);
        sectionTitle.setForeground(Constants.TEXT_DARK);
        sectionTitle.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        panel.add(sectionTitle, BorderLayout.NORTH);

        // Search panel
        JPanel searchPanel = new JPanel(new BorderLayout(Constants.SPACING_BUTTONS, 0));
        searchPanel.setOpaque(false);
        searchPanel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));

        searchField = new ModernTextField();
        searchField.setPlaceholder(" Search by name or username...");
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterStaff(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterStaff(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterStaff(); }
        });
        searchPanel.add(searchField, BorderLayout.CENTER);

        ModernButton refreshBtn = new ModernButton("⟳ Refresh");
        refreshBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        refreshBtn.addActionListener(e -> {
            loadStaffData();
            searchField.setText("");
        });
        searchPanel.add(refreshBtn, BorderLayout.EAST);

        panel.add(searchPanel, BorderLayout.NORTH);

        // Table
        String[] columns = {"ID", "Username", "Full Name", "Role", "Email", "Status", "Last Login"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        staffTable = new JTable(tableModel);
        staffTable.setFont(Constants.FONT_VALUE);
        staffTable.setRowHeight(Constants.TABLE_ROW_HEIGHT);
        staffTable.setShowGrid(true);
        staffTable.setGridColor(Constants.BORDER_GRAY);
        staffTable.setSelectionBackground(new Color(64, 128, 255, 50));
        staffTable.setSelectionForeground(Constants.TEXT_DARK);
        staffTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        staffTable.setAutoCreateRowSorter(true);

        // Custom renderer for status column
        staffTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if ("Active".equals(value)) {
                    setForeground(Constants.SUCCESS_GREEN);
                } else {
                    setForeground(Constants.ERROR_RED);
                }
                setFont(Constants.FONT_VALUE);
                return c;
            }
        });

        // Table header
        JTableHeader header = staffTable.getTableHeader();
        header.setFont(Constants.FONT_LABEL);
        header.setBackground(Constants.PRIMARY_BLUE);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(100, 40));

        // Set column widths
        staffTable.getColumnModel().getColumn(0).setPreferredWidth(50);   // ID
        staffTable.getColumnModel().getColumn(1).setPreferredWidth(120);  // Username
        staffTable.getColumnModel().getColumn(2).setPreferredWidth(150);  // Full Name
        staffTable.getColumnModel().getColumn(3).setPreferredWidth(100);  // Role
        staffTable.getColumnModel().getColumn(4).setPreferredWidth(180);  // Email
        staffTable.getColumnModel().getColumn(5).setPreferredWidth(80);   // Status
        staffTable.getColumnModel().getColumn(6).setPreferredWidth(150);  // Last Login

        // Add sorter
        tableSorter = new TableRowSorter<>(tableModel);
        staffTable.setRowSorter(tableSorter);

        staffTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && staffTable.getSelectedRow() != -1) {
                loadSelectedStaff();
            }
        });

        JScrollPane scrollPane = new JScrollPane(staffTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));
        scrollPane.getViewport().setBackground(Constants.CARD_WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createFormPanel() {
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

        // Section title
        JLabel sectionTitle = new JLabel("Staff Details");
        sectionTitle.setFont(Constants.FONT_SECTION_TITLE);
        sectionTitle.setForeground(Constants.TEXT_DARK);
        sectionTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sectionTitle);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Username
        panel.add(createFieldPanel(" Username *", usernameField = new ModernTextField()));
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Password
        JPanel passwordPanel = new JPanel(new BorderLayout(5, 5));
        passwordPanel.setOpaque(false);
        passwordPanel.setMaximumSize(new Dimension(400, 70));
        passwordPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLabel = new JLabel(" Password *");
        passLabel.setFont(Constants.FONT_LABEL);
        passLabel.setForeground(Constants.TEXT_GRAY);
        passwordPanel.add(passLabel, BorderLayout.NORTH);

        passwordField = new JPasswordField();
        passwordField.setFont(Constants.FONT_VALUE);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1, true),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        passwordField.setPreferredSize(new Dimension(400, Constants.INPUT_HEIGHT));
        passwordPanel.add(passwordField, BorderLayout.CENTER);

        panel.add(passwordPanel);
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Full Name
        panel.add(createFieldPanel(" Full Name *", fullNameField = new ModernTextField()));
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Email
        panel.add(createFieldPanel(" Email", emailField = new ModernTextField()));
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Role
        JPanel rolePanel = new JPanel(new BorderLayout(5, 5));
        rolePanel.setOpaque(false);
        rolePanel.setMaximumSize(new Dimension(400, 70));
        rolePanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel roleLabel = new JLabel(" Role");
        roleLabel.setFont(Constants.FONT_LABEL);
        roleLabel.setForeground(Constants.TEXT_GRAY);
        rolePanel.add(roleLabel, BorderLayout.NORTH);

        roleCombo = new JComboBox<>(User.Role.values());
        roleCombo.setFont(Constants.FONT_VALUE);
        roleCombo.setBackground(Constants.CARD_WHITE);
        roleCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        roleCombo.setPreferredSize(new Dimension(400, Constants.INPUT_HEIGHT));
        rolePanel.add(roleCombo, BorderLayout.CENTER);

        panel.add(rolePanel);
        panel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Active status
        JPanel activePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        activePanel.setOpaque(false);
        activePanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        activeCheckBox = new JCheckBox("Active Account");
        activeCheckBox.setFont(Constants.FONT_VALUE);
        activeCheckBox.setForeground(Constants.TEXT_DARK);
        activeCheckBox.setOpaque(false);
        activeCheckBox.setSelected(true);
        activePanel.add(activeCheckBox);

        panel.add(activePanel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Buttons
        JPanel buttonPanel = new JPanel(new GridLayout(1, 4, Constants.SPACING_BUTTONS, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonPanel.setMaximumSize(new Dimension(400, 50));

        addBtn = new ModernButton(" ADD");
        addBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        addBtn.addActionListener(e -> addStaff());
        buttonPanel.add(addBtn);

        updateBtn = new ModernButton(" UPDATE");
        updateBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        updateBtn.addActionListener(e -> updateStaff());
        buttonPanel.add(updateBtn);

        deleteBtn = new ModernButton(" DELETE");
        deleteBtn.setBackgroundColor(Constants.ERROR_RED);
        deleteBtn.addActionListener(e -> deleteStaff());
        buttonPanel.add(deleteBtn);

        clearBtn = new ModernButton(" CLEAR");
        clearBtn.setBackgroundColor(Constants.TEXT_GRAY);
        clearBtn.addActionListener(e -> clearForm());
        buttonPanel.add(clearBtn);

        panel.add(buttonPanel);

        return panel;
    }

    private JPanel createFieldPanel(String label, ModernTextField field) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(400, 70));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel jlabel = new JLabel(label);
        jlabel.setFont(Constants.FONT_LABEL);
        jlabel.setForeground(Constants.TEXT_GRAY);
        panel.add(jlabel, BorderLayout.NORTH);

        field.setPlaceholder("Enter " + label.toLowerCase().replace("*", "").trim());
        field.setPreferredSize(new Dimension(400, Constants.INPUT_HEIGHT));
        panel.add(field, BorderLayout.CENTER);

        return panel;
    }

    private void loadStaffData() {
        tableModel.setRowCount(0);

        String query = "SELECT id, username, full_name, role, email, is_active, last_login FROM users ORDER BY id";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add(rs.getInt("id"));
                row.add(rs.getString("username"));
                row.add(rs.getString("full_name"));
                row.add(rs.getString("role"));
                row.add(rs.getString("email"));
                row.add(rs.getBoolean("is_active") ? "Active" : "Inactive");

                LocalDateTime lastLogin = rs.getTimestamp("last_login") != null ?
                        rs.getTimestamp("last_login").toLocalDateTime() : null;
                row.add(lastLogin != null ? lastLogin.format(formatter) : "Never");

                tableModel.addRow(row);
            }

        } catch (Exception e) {
            e.printStackTrace();
            showErrorDialog("Error loading staff data: " + e.getMessage());
        }
    }

    private void filterStaff() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            tableSorter.setRowFilter(null);
        } else {
            tableSorter.setRowFilter(RowFilter.regexFilter("(?i)" + searchText, 1, 2)); // Search in username and full name
        }
    }

    private void loadSelectedStaff() {
        int viewRow = staffTable.getSelectedRow();
        if (viewRow < 0) return;

        int modelRow = staffTable.convertRowIndexToModel(viewRow);

        selectedStaffId = (int) tableModel.getValueAt(modelRow, 0);
        usernameField.setText(tableModel.getValueAt(modelRow, 1).toString());
        fullNameField.setText(tableModel.getValueAt(modelRow, 2).toString());

        String role = tableModel.getValueAt(modelRow, 3).toString();
        roleCombo.setSelectedItem(User.Role.valueOf(role));

        emailField.setText(tableModel.getValueAt(modelRow, 4).toString());
        activeCheckBox.setSelected("Active".equals(tableModel.getValueAt(modelRow, 5)));

        // Disable username and password for editing
        usernameField.setEnabled(false);
        passwordField.setEnabled(false);
        passwordField.setText("");
    }

    private void addStaff() {
        if (!validateInput(true)) return;

        String query = """
            INSERT INTO users (username, password, full_name, email, role, is_active, created_at) 
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, usernameField.getText().trim());
            pstmt.setString(2, new String(passwordField.getPassword()));
            pstmt.setString(3, fullNameField.getText().trim());
            pstmt.setString(4, emailField.getText().trim());
            pstmt.setString(5, roleCombo.getSelectedItem().toString());
            pstmt.setBoolean(6, activeCheckBox.isSelected());
            pstmt.setTimestamp(7, java.sql.Timestamp.valueOf(LocalDateTime.now()));

            pstmt.executeUpdate();

            logActivity("ADD_STAFF", "Added new staff: " + usernameField.getText().trim());
            showSuccessDialog("Staff member added successfully!");
            loadStaffData();
            clearForm();

        } catch (Exception e) {
            e.printStackTrace();
            showErrorDialog("Error adding staff: " + e.getMessage());
        }
    }

    private void updateStaff() {
        if (selectedStaffId == -1) {
            showErrorDialog("Please select a staff member to update");
            return;
        }

        if (!validateInput(false)) return;

        String query = "UPDATE users SET full_name = ?, email = ?, role = ?, is_active = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, fullNameField.getText().trim());
            pstmt.setString(2, emailField.getText().trim());
            pstmt.setString(3, roleCombo.getSelectedItem().toString());
            pstmt.setBoolean(4, activeCheckBox.isSelected());
            pstmt.setInt(5, selectedStaffId);

            pstmt.executeUpdate();

            logActivity("UPDATE_STAFF", "Updated staff ID: " + selectedStaffId);
            showSuccessDialog("Staff member updated successfully!");
            loadStaffData();
            clearForm();

        } catch (Exception e) {
            e.printStackTrace();
            showErrorDialog("Error updating staff: " + e.getMessage());
        }
    }

    private void deleteStaff() {
        if (selectedStaffId == -1) {
            showErrorDialog("Please select a staff member to delete");
            return;
        }

        if (selectedStaffId == currentUser.getId()) {
            showErrorDialog("You cannot delete your own account!");
            return;
        }

        int confirm = showConfirmDialog(
                "Delete Staff Member",
                "Are you sure you want to delete this staff member?\nThis action cannot be undone."
        );

        if (confirm == JOptionPane.YES_OPTION) {
            String query = "DELETE FROM users WHERE id = ?";

            try (Connection conn = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {

                pstmt.setInt(1, selectedStaffId);
                pstmt.executeUpdate();

                logActivity("DELETE_STAFF", "Deleted staff ID: " + selectedStaffId);
                showSuccessDialog("Staff member deleted successfully!");
                loadStaffData();
                clearForm();

            } catch (Exception e) {
                e.printStackTrace();
                showErrorDialog("Error deleting staff: " + e.getMessage());
            }
        }
    }

    private boolean validateInput(boolean isNew) {
        if (usernameField.getText().trim().isEmpty()) {
            showErrorDialog("Username is required");
            return false;
        }

        if (isNew && passwordField.getPassword().length < 6) {
            showErrorDialog("Password must be at least 6 characters");
            return false;
        }

        if (fullNameField.getText().trim().isEmpty()) {
            showErrorDialog("Full name is required");
            return false;
        }

        String email = emailField.getText().trim();
        if (!email.isEmpty() && !email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            showErrorDialog("Invalid email format");
            return false;
        }

        return true;
    }

    private void clearForm() {
        selectedStaffId = -1;
        usernameField.setText("");
        usernameField.setEnabled(true);
        passwordField.setText("");
        passwordField.setEnabled(true);
        fullNameField.setText("");
        emailField.setText("");
        roleCombo.setSelectedIndex(0);
        activeCheckBox.setSelected(true);
        staffTable.clearSelection();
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
}