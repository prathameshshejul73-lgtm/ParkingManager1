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
import java.time.format.DateTimeFormatter;
import java.util.Vector;

/**
 * Problem Reports Management - WITH SCROLLING ON ALL TABS
 */
public class ProblemsFrame extends JFrame {

    private User currentUser;

    // UI Components
    private JTabbedPane tabbedPane;
    private JTable problemsTable;
    private DefaultTableModel tableModel;
    private ModernTextField searchField;
    private JComboBox<String> statusFilterCombo;
    private JComboBox<String> priorityFilterCombo;
    private JLabel totalProblemsLabel;

    // New Problem Form
    private ModernTextField reporterNameField;
    private ModernTextField reporterPhoneField;
    private ModernTextField reporterEmailField;
    private JComboBox<String> problemTypeCombo;
    private JComboBox<String> priorityCombo;
    private JComboBox<String> locationCombo;
    private JTextArea descriptionArea;
    private JComboBox<String> assignedToCombo;
    private JLabel ticketNumberLabel;

    // Problem Details
    private JLabel detailTicketLabel;
    private JLabel detailStatusLabel;
    private JLabel detailPriorityLabel;
    private JLabel detailTypeLabel;
    private JLabel detailReporterLabel;
    private JLabel detailLocationLabel;
    private JLabel detailCreatedLabel;
    private JLabel detailAssignedLabel;
    private JTextArea detailDescriptionArea;
    private JTextArea resolutionArea;

    // Timer for auto-refresh
    private Timer refreshTimer;

    public ProblemsFrame(User user) {
        this.currentUser = user;
        initializeUI();
        loadProblems();
        loadStaffForAssignment();
        startAutoRefresh();
    }

    private void initializeUI() {
        setTitle("Parking Manager - Problem Reports");
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Constants.BACKGROUND_LIGHT);
        mainPanel.setBorder(new EmptyBorder(Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER,
                Constants.SPACING_OUTER));

        JLabel titleLabel = new JLabel("Problem Reports");
        titleLabel.setFont(Constants.FONT_PAGE_TITLE);
        titleLabel.setForeground(Constants.TEXT_DARK);
        titleLabel.setBorder(new EmptyBorder(0, 0, Constants.SPACING_SECTION, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(Constants.FONT_LABEL);
        tabbedPane.setBackground(Constants.CARD_WHITE);
        tabbedPane.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));

        tabbedPane.addTab("All Problems", createAllProblemsPanel());
        tabbedPane.addTab("Report Problem", createNewProblemPanel());

        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JPanel createAllProblemsPanel() {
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
        searchField.setPlaceholder("Ticket #, Reporter, Location...");
        searchField.setPreferredSize(new Dimension(200, Constants.INPUT_HEIGHT));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterProblems(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterProblems(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterProblems(); }
        });
        filterPanel.add(searchField);

        filterPanel.add(new JLabel("Status:"));
        statusFilterCombo = new JComboBox<>(new String[]{"All", "Open", "In Progress", "Resolved", "Closed"});
        statusFilterCombo.setFont(Constants.FONT_VALUE);
        statusFilterCombo.setPreferredSize(new Dimension(120, Constants.INPUT_HEIGHT));
        statusFilterCombo.addActionListener(e -> filterProblems());
        filterPanel.add(statusFilterCombo);

        filterPanel.add(new JLabel("Priority:"));
        priorityFilterCombo = new JComboBox<>(new String[]{"All", "Low", "Medium", "High", "Critical"});
        priorityFilterCombo.setFont(Constants.FONT_VALUE);
        priorityFilterCombo.setPreferredSize(new Dimension(120, Constants.INPUT_HEIGHT));
        priorityFilterCombo.addActionListener(e -> filterProblems());
        filterPanel.add(priorityFilterCombo);

        ModernButton refreshBtn = new ModernButton("Refresh");
        refreshBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        refreshBtn.addActionListener(e -> loadProblems());
        filterPanel.add(refreshBtn);

        topPanel.add(filterPanel, BorderLayout.WEST);

        totalProblemsLabel = new JLabel("Total Problems: 0");
        totalProblemsLabel.setFont(Constants.FONT_LABEL);
        totalProblemsLabel.setForeground(Constants.TEXT_GRAY);
        topPanel.add(totalProblemsLabel, BorderLayout.EAST);

        panel.add(topPanel, BorderLayout.NORTH);

        // Table
        String[] columns = {"Ticket #", "Type", "Priority", "Status", "Reporter", "Location", "Created", "Assigned To"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        problemsTable = new JTable(tableModel);
        problemsTable.setFont(Constants.FONT_SMALL);
        problemsTable.setRowHeight(32);
        problemsTable.setShowGrid(true);
        problemsTable.setGridColor(Constants.BORDER_GRAY);
        problemsTable.setSelectionBackground(new Color(64, 128, 255, 50));

        // Priority renderer
        problemsTable.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                String priority = value.toString();
                if ("Critical".equals(priority)) {
                    setForeground(Constants.ERROR_RED);
                    setFont(Constants.FONT_SMALL.deriveFont(Font.BOLD));
                } else if ("High".equals(priority)) {
                    setForeground(Constants.WARNING_ORANGE);
                } else if ("Medium".equals(priority)) {
                    setForeground(Constants.PRIMARY_BLUE);
                } else {
                    setForeground(Constants.SUCCESS_GREEN);
                }
                return c;
            }
        });

        // Status renderer
        problemsTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                String status = value.toString();
                if ("Open".equals(status)) {
                    setForeground(Constants.ERROR_RED);
                } else if ("In Progress".equals(status)) {
                    setForeground(Constants.WARNING_ORANGE);
                } else if ("Resolved".equals(status)) {
                    setForeground(Constants.SUCCESS_GREEN);
                } else {
                    setForeground(Constants.TEXT_GRAY);
                }
                return c;
            }
        });

        JTableHeader header = problemsTable.getTableHeader();
        header.setFont(Constants.FONT_LABEL);
        header.setBackground(Constants.PRIMARY_BLUE);
        header.setForeground(Color.WHITE);

        problemsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && problemsTable.getSelectedRow() != -1) {
                showProblemDetails();
            }
        });

        // SCROLLABLE TABLE
        JScrollPane tableScroll = new JScrollPane(problemsTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));
        tableScroll.getViewport().setBackground(Constants.CARD_WHITE);
        tableScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScroll.getVerticalScrollBar().setUnitIncrement(16);

        panel.add(tableScroll, BorderLayout.CENTER);

        // Problem details panel
        panel.add(createProblemDetailsPanel(), BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createProblemDetailsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(248, 249, 250));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1),
                new EmptyBorder(15, 15, 15, 15)
        ));

        JLabel titleLabel = new JLabel("Problem Details");
        titleLabel.setFont(Constants.FONT_SUBSECTION);
        titleLabel.setForeground(Constants.TEXT_DARK);
        panel.add(titleLabel);

        panel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        JPanel detailsGrid = new JPanel(new GridLayout(4, 2, Constants.SPACING_GRID, Constants.SPACING_LABEL_FIELD));
        detailsGrid.setOpaque(false);

        detailsGrid.add(createDetailLabel("Ticket #:"));
        detailTicketLabel = createDetailValue("-");
        detailsGrid.add(detailTicketLabel);

        detailsGrid.add(createDetailLabel("Status:"));
        detailStatusLabel = createDetailValue("-");
        detailsGrid.add(detailStatusLabel);

        detailsGrid.add(createDetailLabel("Priority:"));
        detailPriorityLabel = createDetailValue("-");
        detailsGrid.add(detailPriorityLabel);

        detailsGrid.add(createDetailLabel("Type:"));
        detailTypeLabel = createDetailValue("-");
        detailsGrid.add(detailTypeLabel);

        detailsGrid.add(createDetailLabel("Reporter:"));
        detailReporterLabel = createDetailValue("-");
        detailsGrid.add(detailReporterLabel);

        detailsGrid.add(createDetailLabel("Location:"));
        detailLocationLabel = createDetailValue("-");
        detailsGrid.add(detailLocationLabel);

        detailsGrid.add(createDetailLabel("Created:"));
        detailCreatedLabel = createDetailValue("-");
        detailsGrid.add(detailCreatedLabel);

        detailsGrid.add(createDetailLabel("Assigned To:"));
        detailAssignedLabel = createDetailValue("-");
        detailsGrid.add(detailAssignedLabel);

        panel.add(detailsGrid);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        JLabel descTitle = new JLabel("Description:");
        descTitle.setFont(Constants.FONT_LABEL);
        descTitle.setForeground(Constants.TEXT_GRAY);
        panel.add(descTitle);

        panel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        detailDescriptionArea = new JTextArea(3, 50);
        detailDescriptionArea.setEditable(false);
        detailDescriptionArea.setFont(Constants.FONT_VALUE);
        detailDescriptionArea.setLineWrap(true);
        detailDescriptionArea.setWrapStyleWord(true);
        detailDescriptionArea.setBackground(new Color(240, 240, 240));
        detailDescriptionArea.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));

        // SCROLLABLE DESCRIPTION AREA
        JScrollPane descScroll = new JScrollPane(detailDescriptionArea);
        descScroll.setPreferredSize(new Dimension(500, 80));
        descScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        descScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        descScroll.getVerticalScrollBar().setUnitIncrement(16);
        panel.add(descScroll);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        JLabel resolutionTitle = new JLabel("Resolution Notes:");
        resolutionTitle.setFont(Constants.FONT_LABEL);
        resolutionTitle.setForeground(Constants.TEXT_GRAY);
        panel.add(resolutionTitle);

        panel.add(Box.createVerticalStrut(Constants.SPACING_LABEL_FIELD));

        resolutionArea = new JTextArea(3, 50);
        resolutionArea.setFont(Constants.FONT_VALUE);
        resolutionArea.setLineWrap(true);
        resolutionArea.setWrapStyleWord(true);
        resolutionArea.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));

        // SCROLLABLE RESOLUTION AREA
        JScrollPane resolutionScroll = new JScrollPane(resolutionArea);
        resolutionScroll.setPreferredSize(new Dimension(500, 80));
        resolutionScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        resolutionScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        resolutionScroll.getVerticalScrollBar().setUnitIncrement(16);
        panel.add(resolutionScroll);

        panel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, Constants.SPACING_BUTTONS, 0));
        actionPanel.setOpaque(false);

        ModernButton assignBtn = new ModernButton("Assign to Me");
        assignBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        assignBtn.addActionListener(e -> assignToMe());
        actionPanel.add(assignBtn);

        ModernButton startBtn = new ModernButton("Start Progress");
        startBtn.setBackgroundColor(Constants.WARNING_ORANGE);
        startBtn.addActionListener(e -> updateStatus("In Progress"));
        actionPanel.add(startBtn);

        ModernButton resolveBtn = new ModernButton("Resolve");
        resolveBtn.setBackgroundColor(Constants.SUCCESS_GREEN);
        resolveBtn.addActionListener(e -> resolveProblem());
        actionPanel.add(resolveBtn);

        ModernButton closeBtn = new ModernButton("Close");
        closeBtn.setBackgroundColor(Constants.TEXT_GRAY);
        closeBtn.addActionListener(e -> updateStatus("Closed"));
        actionPanel.add(closeBtn);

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

    private JPanel createNewProblemPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Constants.CARD_WHITE);
        panel.setBorder(new EmptyBorder(Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD,
                Constants.SPACING_CARD));

        // Create content panel with proper layout
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(Constants.CARD_WHITE);
        contentPanel.setBorder(new EmptyBorder(0, 20, 0, 20));

        // Ticket number preview
        JPanel ticketPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ticketPanel.setOpaque(false);
        ticketPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel ticketLabel = new JLabel("Ticket #: ");
        ticketLabel.setFont(Constants.FONT_LABEL);
        ticketLabel.setForeground(Constants.TEXT_GRAY);
        ticketPanel.add(ticketLabel);

        ticketNumberLabel = new JLabel("PRB" + System.currentTimeMillis() % 10000);
        ticketNumberLabel.setFont(new Font("Inter", Font.BOLD, 18));
        ticketNumberLabel.setForeground(Constants.PRIMARY_BLUE);
        ticketPanel.add(ticketNumberLabel);

        contentPanel.add(ticketPanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Reporter Information
        contentPanel.add(createLeftAlignedSectionTitle("Reporter Information"));

        contentPanel.add(createLeftAlignedFieldPanel("Reporter Name *", reporterNameField = new ModernTextField()));
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        contentPanel.add(createLeftAlignedFieldPanel("Phone Number *", reporterPhoneField = new ModernTextField()));
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        contentPanel.add(createLeftAlignedFieldPanel("Email", reporterEmailField = new ModernTextField()));
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));

        // Problem Details
        contentPanel.add(createLeftAlignedSectionTitle("Problem Details"));

        // Problem Type
        JPanel typePanel = new JPanel(new BorderLayout(5, 5));
        typePanel.setOpaque(false);
        typePanel.setMaximumSize(new Dimension(500, 70));
        typePanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel typeLabel = new JLabel("Problem Type *");
        typeLabel.setFont(Constants.FONT_LABEL);
        typeLabel.setForeground(Constants.TEXT_DARK);
        typePanel.add(typeLabel, BorderLayout.NORTH);

        problemTypeCombo = new JComboBox<>(new String[]{
                "Payment Issue", "Parking Spot Problem", "Gate Malfunction",
                "Lighting Issue", "Cleanliness", "Security Concern", "Equipment Malfunction", "Other"
        });
        problemTypeCombo.setFont(Constants.FONT_VALUE);
        problemTypeCombo.setBackground(Constants.CARD_WHITE);
        problemTypeCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        problemTypeCombo.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        typePanel.add(problemTypeCombo, BorderLayout.CENTER);

        contentPanel.add(typePanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Priority
        JPanel priorityPanel = new JPanel(new BorderLayout(5, 5));
        priorityPanel.setOpaque(false);
        priorityPanel.setMaximumSize(new Dimension(500, 70));
        priorityPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel priorityLabel = new JLabel("Priority *");
        priorityLabel.setFont(Constants.FONT_LABEL);
        priorityLabel.setForeground(Constants.TEXT_DARK);
        priorityPanel.add(priorityLabel, BorderLayout.NORTH);

        priorityCombo = new JComboBox<>(new String[]{"Low", "Medium", "High", "Critical"});
        priorityCombo.setFont(Constants.FONT_VALUE);
        priorityCombo.setBackground(Constants.CARD_WHITE);
        priorityCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        priorityCombo.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        priorityPanel.add(priorityCombo, BorderLayout.CENTER);

        contentPanel.add(priorityPanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Location
        JPanel locationPanel = new JPanel(new BorderLayout(5, 5));
        locationPanel.setOpaque(false);
        locationPanel.setMaximumSize(new Dimension(500, 70));
        locationPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel locationLabel = new JLabel("Location *");
        locationLabel.setFont(Constants.FONT_LABEL);
        locationLabel.setForeground(Constants.TEXT_DARK);
        locationPanel.add(locationLabel, BorderLayout.NORTH);

        locationCombo = new JComboBox<>(new String[]{
                "Entrance Gate", "Exit Gate", "Floor B1", "Floor B2", "Floor B3",
                "Floor B4", "Floor B5", "Elevator Area", "Stairwell", "Payment Kiosk", "Other"
        });
        locationCombo.setFont(Constants.FONT_VALUE);
        locationCombo.setBackground(Constants.CARD_WHITE);
        locationCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
        locationCombo.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
        locationPanel.add(locationCombo, BorderLayout.CENTER);

        contentPanel.add(locationPanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Description (with scroll)
        JPanel descPanel = new JPanel(new BorderLayout(5, 5));
        descPanel.setOpaque(false);
        descPanel.setMaximumSize(new Dimension(500, 150));
        descPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descLabel = new JLabel("Description *");
        descLabel.setFont(Constants.FONT_LABEL);
        descLabel.setForeground(Constants.TEXT_DARK);
        descPanel.add(descLabel, BorderLayout.NORTH);

        descriptionArea = new JTextArea(5, 40);
        descriptionArea.setFont(Constants.FONT_VALUE);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY));

        // SCROLLABLE DESCRIPTION
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setPreferredSize(new Dimension(500, 100));
        descScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        descScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        descScroll.getVerticalScrollBar().setUnitIncrement(16);
        descPanel.add(descScroll, BorderLayout.CENTER);

        contentPanel.add(descPanel);
        contentPanel.add(Box.createVerticalStrut(Constants.SPACING_FIELD_NEXT));

        // Assignment (for admins)
        if (currentUser.isAdmin()) {
            JPanel assignPanel = new JPanel(new BorderLayout(5, 5));
            assignPanel.setOpaque(false);
            assignPanel.setMaximumSize(new Dimension(500, 70));
            assignPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel assignLabel = new JLabel("Assign To");
            assignLabel.setFont(Constants.FONT_LABEL);
            assignLabel.setForeground(Constants.TEXT_DARK);
            assignPanel.add(assignLabel, BorderLayout.NORTH);

            assignedToCombo = new JComboBox<>();
            assignedToCombo.addItem("Unassigned");
            assignedToCombo.setFont(Constants.FONT_VALUE);
            assignedToCombo.setBackground(Constants.CARD_WHITE);
            assignedToCombo.setBorder(BorderFactory.createLineBorder(Constants.BORDER_GRAY, 1));
            assignedToCombo.setPreferredSize(new Dimension(500, Constants.INPUT_HEIGHT));
            assignPanel.add(assignedToCombo, BorderLayout.CENTER);

            contentPanel.add(assignPanel);
            contentPanel.add(Box.createVerticalStrut(Constants.SPACING_SECTION));
        }

        // Submit button
        ModernButton submitBtn = new ModernButton("Submit Report");
        submitBtn.setBackgroundColor(Constants.PRIMARY_BLUE);
        submitBtn.setFont(Constants.FONT_BUTTON);
        submitBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitBtn.setMaximumSize(new Dimension(300, 50));
        submitBtn.addActionListener(e -> submitProblem());
        contentPanel.add(submitBtn);

        // SCROLLABLE CONTENT PANEL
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

    private void loadProblems() {
        tableModel.setRowCount(0);

        String query = "SELECT p.id, p.problem_type, p.priority, p.status, " +
                "p.reporter_name, p.location, p.created_at, u.username as assigned_to " +
                "FROM problems p " +
                "LEFT JOIN users u ON p.assigned_to = u.id " +
                "ORDER BY p.created_at DESC LIMIT 1000";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            int count = 0;

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                row.add("PRB" + String.format("%05d", rs.getInt("id")));
                row.add(rs.getString("problem_type"));
                row.add(rs.getString("priority"));
                row.add(rs.getString("status"));
                row.add(rs.getString("reporter_name"));
                row.add(rs.getString("location"));

                Timestamp ts = rs.getTimestamp("created_at");
                row.add(ts != null ? ts.toLocalDateTime().format(formatter) : "-");

                row.add(rs.getString("assigned_to") != null ? rs.getString("assigned_to") : "Unassigned");

                tableModel.addRow(row);
                count++;
            }

            totalProblemsLabel.setText("Total Problems: " + count);

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading problems: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadStaffForAssignment() {
        if (!currentUser.isAdmin() || assignedToCombo == null) return;

        String query = "SELECT username FROM users WHERE role = 'STAFF' ORDER BY username";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                assignedToCombo.addItem(rs.getString("username"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void filterProblems() {
        String searchText = searchField.getText().toLowerCase();
        String statusFilter = (String) statusFilterCombo.getSelectedItem();
        String priorityFilter = (String) priorityFilterCombo.getSelectedItem();

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            boolean matches = true;

            if (!searchText.isEmpty()) {
                String ticket = tableModel.getValueAt(i, 0).toString().toLowerCase();
                String reporter = tableModel.getValueAt(i, 4).toString().toLowerCase();
                String location = tableModel.getValueAt(i, 5).toString().toLowerCase();
                matches = ticket.contains(searchText) || reporter.contains(searchText) || location.contains(searchText);
            }

            if (matches && !"All".equals(statusFilter)) {
                String status = tableModel.getValueAt(i, 3).toString();
                matches = status.equals(statusFilter);
            }

            if (matches && !"All".equals(priorityFilter)) {
                String priority = tableModel.getValueAt(i, 2).toString();
                matches = priority.equals(priorityFilter);
            }
        }
    }

    private void showProblemDetails() {
        int selectedRow = problemsTable.getSelectedRow();
        if (selectedRow < 0) return;

        detailTicketLabel.setText(tableModel.getValueAt(selectedRow, 0).toString());
        detailTypeLabel.setText(tableModel.getValueAt(selectedRow, 1).toString());
        detailPriorityLabel.setText(tableModel.getValueAt(selectedRow, 2).toString());
        detailStatusLabel.setText(tableModel.getValueAt(selectedRow, 3).toString());
        detailReporterLabel.setText(tableModel.getValueAt(selectedRow, 4).toString());
        detailLocationLabel.setText(tableModel.getValueAt(selectedRow, 5).toString());
        detailCreatedLabel.setText(tableModel.getValueAt(selectedRow, 6).toString());
        detailAssignedLabel.setText(tableModel.getValueAt(selectedRow, 7).toString());

        String status = tableModel.getValueAt(selectedRow, 3).toString();
        if ("Open".equals(status)) {
            detailStatusLabel.setForeground(Constants.ERROR_RED);
        } else if ("In Progress".equals(status)) {
            detailStatusLabel.setForeground(Constants.WARNING_ORANGE);
        } else if ("Resolved".equals(status)) {
            detailStatusLabel.setForeground(Constants.SUCCESS_GREEN);
        } else {
            detailStatusLabel.setForeground(Constants.TEXT_GRAY);
        }

        String ticketId = tableModel.getValueAt(selectedRow, 0).toString().replace("PRB", "");
        loadProblemDescription(Integer.parseInt(ticketId));
    }

    private void loadProblemDescription(int problemId) {
        String query = "SELECT description FROM problems WHERE id = ?";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, problemId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                detailDescriptionArea.setText(rs.getString("description"));
            } else {
                detailDescriptionArea.setText("");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void submitProblem() {
        if (reporterNameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Reporter name is required", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (reporterPhoneField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Phone number is required", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (descriptionArea.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Description is required", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String query = "INSERT INTO problems " +
                "(problem_type, priority, status, reporter_name, reporter_phone, reporter_email, " +
                "location, description, assigned_to, created_by) " +
                "VALUES (?, ?, 'Open', ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, (String) problemTypeCombo.getSelectedItem());
            pstmt.setString(2, (String) priorityCombo.getSelectedItem());
            pstmt.setString(3, reporterNameField.getText().trim());
            pstmt.setString(4, reporterPhoneField.getText().trim());
            pstmt.setString(5, reporterEmailField.getText().trim().isEmpty() ? null : reporterEmailField.getText().trim());
            pstmt.setString(6, (String) locationCombo.getSelectedItem());
            pstmt.setString(7, descriptionArea.getText().trim());

            if (currentUser.isAdmin() && assignedToCombo != null && !"Unassigned".equals(assignedToCombo.getSelectedItem())) {
                String userQuery = "SELECT id FROM users WHERE username = ?";
                try (PreparedStatement userStmt = conn.prepareStatement(userQuery)) {
                    userStmt.setString(1, (String) assignedToCombo.getSelectedItem());
                    ResultSet rs = userStmt.executeQuery();
                    if (rs.next()) {
                        pstmt.setInt(8, rs.getInt("id"));
                    } else {
                        pstmt.setNull(8, java.sql.Types.INTEGER);
                    }
                }
            } else {
                pstmt.setNull(8, java.sql.Types.INTEGER);
            }

            pstmt.setInt(9, currentUser.getId());

            pstmt.executeUpdate();

            logActivity("REPORT_PROBLEM", "New problem reported by " + reporterNameField.getText().trim());

            JOptionPane.showMessageDialog(this, "Problem reported successfully!\nTicket #: " + ticketNumberLabel.getText(),
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            clearProblemForm();
            loadProblems();
            tabbedPane.setSelectedIndex(0);

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error submitting problem: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearProblemForm() {
        reporterNameField.setText("");
        reporterPhoneField.setText("");
        reporterEmailField.setText("");
        problemTypeCombo.setSelectedIndex(0);
        priorityCombo.setSelectedIndex(1);
        locationCombo.setSelectedIndex(0);
        descriptionArea.setText("");
        if (assignedToCombo != null) {
            assignedToCombo.setSelectedIndex(0);
        }
        ticketNumberLabel.setText("PRB" + System.currentTimeMillis() % 10000);
    }

    private void assignToMe() {
        if (detailTicketLabel.getText().equals("-")) {
            JOptionPane.showMessageDialog(this, "Please select a problem first", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int problemId = Integer.parseInt(detailTicketLabel.getText().replace("PRB", ""));

        String query = "UPDATE problems SET assigned_to = ?, status = 'In Progress' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, currentUser.getId());
            pstmt.setInt(2, problemId);
            pstmt.executeUpdate();

            logActivity("ASSIGN_PROBLEM", "Assigned problem " + detailTicketLabel.getText() + " to self");

            JOptionPane.showMessageDialog(this, "Problem assigned to you", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadProblems();

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error assigning problem: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStatus(String status) {
        if (detailTicketLabel.getText().equals("-")) {
            JOptionPane.showMessageDialog(this, "Please select a problem first", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int problemId = Integer.parseInt(detailTicketLabel.getText().replace("PRB", ""));

        String query = "UPDATE problems SET status = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, status);
            pstmt.setInt(2, problemId);
            pstmt.executeUpdate();

            logActivity("UPDATE_PROBLEM_STATUS", "Updated problem " + detailTicketLabel.getText() + " to " + status);

            JOptionPane.showMessageDialog(this, "Problem status updated to " + status, "Success",
                    JOptionPane.INFORMATION_MESSAGE);
            loadProblems();

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error updating status: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resolveProblem() {
        if (detailTicketLabel.getText().equals("-")) {
            JOptionPane.showMessageDialog(this, "Please select a problem first", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (resolutionArea.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter resolution notes", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int problemId = Integer.parseInt(detailTicketLabel.getText().replace("PRB", ""));

        String query = "UPDATE problems SET status = 'Resolved', resolved_by = ?, " +
                "resolution_notes = ?, resolved_at = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, currentUser.getId());
            pstmt.setString(2, resolutionArea.getText().trim());
            pstmt.setTimestamp(3, java.sql.Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(4, problemId);
            pstmt.executeUpdate();

            logActivity("RESOLVE_PROBLEM", "Resolved problem " + detailTicketLabel.getText());

            JOptionPane.showMessageDialog(this, "Problem resolved successfully", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
            loadProblems();
            resolutionArea.setText("");

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error resolving problem: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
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
                loadProblems();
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