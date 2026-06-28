package com.pms.views;

import com.pms.components.ModernButton;
import com.pms.components.ModernTextField;
import com.pms.database.DatabaseConnection;
import com.pms.models.User;
import com.pms.utils.Constants;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Login Screen - Clean version without emojis
 */
public class LoginFrame extends JFrame {

    private ModernTextField usernameField;
    private JPasswordField passwordField;
    private JCheckBox showPasswordCheck;
    private JCheckBox rememberMeCheck;
    private ModernButton loginButton;
    private JLabel messageLabel;
    private JLabel loadingLabel;

    public LoginFrame() {
        initializeUI();
    }

    private void initializeUI() {
        setTitle("Parking Manager - Login");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main panel with split layout
        JPanel mainPanel = new JPanel(new GridLayout(1, 2));
        mainPanel.setBackground(Color.WHITE);

        // ===== LEFT PANEL - IMAGE/BRANDING =====
        JPanel leftPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                // Create gradient background
                GradientPaint gradient = new GradientPaint(
                        0, 0, new Color(64, 128, 255),
                        getWidth(), getHeight(), new Color(41, 98, 255)
                );
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());

                // Draw parking lines
                g2d.setColor(new Color(255, 255, 255, 30));
                g2d.setStroke(new BasicStroke(3f));

                for (int i = 0; i < 5; i++) {
                    int y = 150 + i * 100;
                    g2d.drawLine(50, y, getWidth() - 50, y);

                    for (int j = 0; j < 4; j++) {
                        int x = 100 + j * 120;
                        g2d.drawRect(x, y - 40, 100, 60);
                    }
                }

                // Draw text
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Inter", Font.BOLD, 48));
                g2d.drawString("PARKING", 100, 450);
                g2d.drawString("MANAGER", 100, 510);

                g2d.setFont(new Font("Inter", Font.PLAIN, 18));
                g2d.drawString("Enterprise Parking Solution", 100, 580);
            }
        };

        // ===== RIGHT PANEL - LOGIN FORM (LIFTED UP) =====
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBackground(Color.WHITE);

        JPanel loginPanel = new JPanel();
        loginPanel.setLayout(new BoxLayout(loginPanel, BoxLayout.Y_AXIS));
        loginPanel.setBackground(Color.WHITE);
        loginPanel.setBorder(BorderFactory.createEmptyBorder(30, 50, 50, 50)); // Reduced top padding from 50 to 30
        loginPanel.setPreferredSize(new Dimension(400, 500));

        // Logo Placeholder (simple text instead of emoji)
        JLabel logoLabel = new JLabel("PMS");
        logoLabel.setFont(new Font("Inter", Font.BOLD, 36));
        logoLabel.setForeground(new Color(64, 128, 255));
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginPanel.add(logoLabel);

        loginPanel.add(Box.createVerticalStrut(15));

        // Title
        JLabel titleLabel = new JLabel("Welcome Back");
        titleLabel.setFont(new Font("Inter", Font.BOLD, 28));
        titleLabel.setForeground(new Color(33, 37, 41));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginPanel.add(titleLabel);

        loginPanel.add(Box.createVerticalStrut(5));

        // Subtitle
        JLabel subtitleLabel = new JLabel("Sign in to access the parking system");
        subtitleLabel.setFont(new Font("Inter", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(108, 117, 125));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginPanel.add(subtitleLabel);

        loginPanel.add(Box.createVerticalStrut(25));

        // Username field
        JPanel usernamePanel = new JPanel(new BorderLayout(5, 5));
        usernamePanel.setOpaque(false);
        usernamePanel.setMaximumSize(new Dimension(350, 70));
        usernamePanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel userLabel = new JLabel("Username");
        userLabel.setFont(new Font("Inter", Font.BOLD, 13));
        userLabel.setForeground(new Color(108, 117, 125));
        usernamePanel.add(userLabel, BorderLayout.NORTH);

        usernameField = new ModernTextField();
        usernameField.setPlaceholder("Enter your username");
        usernameField.setPreferredSize(new Dimension(350, 45));
        usernameField.setMaximumSize(new Dimension(350, 45));
        usernamePanel.add(usernameField, BorderLayout.CENTER);

        loginPanel.add(usernamePanel);

        loginPanel.add(Box.createVerticalStrut(15));

        // Password field
        JPanel passwordContainer = new JPanel(new BorderLayout(5, 5));
        passwordContainer.setOpaque(false);
        passwordContainer.setMaximumSize(new Dimension(350, 70));
        passwordContainer.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel passLabel = new JLabel("Password");
        passLabel.setFont(new Font("Inter", Font.BOLD, 13));
        passLabel.setForeground(new Color(108, 117, 125));
        passwordContainer.add(passLabel, BorderLayout.NORTH);

        JPanel passFieldPanel = new JPanel(new BorderLayout(10, 0));
        passFieldPanel.setOpaque(false);

        passwordField = new JPasswordField();
        passwordField.setFont(new Font("Inter", Font.PLAIN, 14));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(233, 236, 239), 1, true),
                BorderFactory.createEmptyBorder(12, 15, 12, 15)
        ));
        passwordField.setBackground(Color.WHITE);
        passwordField.setPreferredSize(new Dimension(290, 45));

        passFieldPanel.add(passwordField, BorderLayout.CENTER);

        // Show password as text instead of emoji
        showPasswordCheck = new JCheckBox("Show");
        showPasswordCheck.setFont(new Font("Inter", Font.PLAIN, 12));
        showPasswordCheck.setOpaque(false);
        showPasswordCheck.setFocusPainted(false);
        showPasswordCheck.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        showPasswordCheck.addActionListener(e -> {
            if (showPasswordCheck.isSelected()) {
                passwordField.setEchoChar((char) 0);
            } else {
                passwordField.setEchoChar('•');
            }
        });
        passFieldPanel.add(showPasswordCheck, BorderLayout.EAST);

        passwordContainer.add(passFieldPanel, BorderLayout.CENTER);
        loginPanel.add(passwordContainer);

        loginPanel.add(Box.createVerticalStrut(5));

        // Show Password text
        JPanel showPasswordTextPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        showPasswordTextPanel.setOpaque(false);
        showPasswordTextPanel.setMaximumSize(new Dimension(350, 20));
        showPasswordTextPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Empty panel for spacing
        loginPanel.add(showPasswordTextPanel);

        loginPanel.add(Box.createVerticalStrut(10));

        // Remember me and Forgot password
        JPanel optionsPanel = new JPanel(new BorderLayout());
        optionsPanel.setOpaque(false);
        optionsPanel.setMaximumSize(new Dimension(350, 30));
        optionsPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        rememberMeCheck = new JCheckBox("Remember me");
        rememberMeCheck.setFont(new Font("Inter", Font.PLAIN, 12));
        rememberMeCheck.setForeground(new Color(108, 117, 125));
        rememberMeCheck.setOpaque(false);
        rememberMeCheck.setFocusPainted(false);
        optionsPanel.add(rememberMeCheck, BorderLayout.WEST);

        JLabel forgotLabel = new JLabel("Forgot password?");
        forgotLabel.setFont(new Font("Inter", Font.PLAIN, 12));
        forgotLabel.setForeground(new Color(64, 128, 255));
        forgotLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        forgotLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                JOptionPane.showMessageDialog(LoginFrame.this,
                        "Please contact your system administrator to reset your password.",
                        "Forgot Password",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });
        optionsPanel.add(forgotLabel, BorderLayout.EAST);

        loginPanel.add(optionsPanel);

        loginPanel.add(Box.createVerticalStrut(20));

        // Login button
        loginButton = new ModernButton("SIGN IN");
        loginButton.setBackgroundColor(new Color(64, 128, 255));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(350, 50));
        loginButton.setPreferredSize(new Dimension(350, 50));
        loginButton.setFont(new Font("Inter", Font.BOLD, 16));
        loginButton.addActionListener(e -> performLogin());
        loginPanel.add(loginButton);

        loginPanel.add(Box.createVerticalStrut(15));

        // Message label
        messageLabel = new JLabel(" ");
        messageLabel.setFont(new Font("Inter", Font.PLAIN, 12));
        messageLabel.setForeground(new Color(255, 71, 87));
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginPanel.add(messageLabel);

        // Loading label
        loadingLabel = new JLabel("Authenticating...");
        loadingLabel.setFont(new Font("Inter", Font.PLAIN, 12));
        loadingLabel.setForeground(new Color(64, 128, 255));
        loadingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        loadingLabel.setVisible(false);
        loginPanel.add(loadingLabel);

        loginPanel.add(Box.createVerticalStrut(20));

        // Footer
        JLabel footerLabel = new JLabel("© 2026 Parking Manager System v2.0");
        footerLabel.setFont(new Font("Inter", Font.PLAIN, 11));
        footerLabel.setForeground(new Color(173, 181, 189));
        footerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginPanel.add(footerLabel);

        rightPanel.add(loginPanel);

        mainPanel.add(leftPanel);
        mainPanel.add(rightPanel);

        add(mainPanel);

        // Enter key listener
        getRootPane().setDefaultButton(loginButton);
    }

    private void performLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Please enter username and password");
            return;
        }

        loginButton.setEnabled(false);
        loginButton.setText("SIGNING IN...");
        messageLabel.setText(" ");
        loadingLabel.setVisible(true);

        new Thread(() -> {
            try {
                Thread.sleep(800);

                String query = "SELECT * FROM users WHERE username = ? AND password = ? AND is_active = true";
                try (Connection conn = DatabaseConnection.getInstance().getConnection();
                     PreparedStatement pstmt = conn.prepareStatement(query)) {

                    pstmt.setString(1, username);
                    pstmt.setString(2, password);

                    ResultSet rs = pstmt.executeQuery();

                    if (rs.next()) {
                        User user = new User();
                        user.setId(rs.getInt("id"));
                        user.setUsername(rs.getString("username"));
                        user.setFullName(rs.getString("full_name"));
                        user.setEmail(rs.getString("email"));
                        user.setRole(User.Role.valueOf(rs.getString("role")));

                        SwingUtilities.invokeLater(() -> {
                            loadingLabel.setVisible(false);
                            JOptionPane.showMessageDialog(this,
                                    "Welcome back, " + user.getFullName() + "!",
                                    "Login Successful",
                                    JOptionPane.INFORMATION_MESSAGE);

                            dispose();
                            new DashboardFrame(user).setVisible(true);
                        });

                    } else {
                        SwingUtilities.invokeLater(() -> {
                            loadingLabel.setVisible(false);
                            messageLabel.setText("Invalid username or password");
                            loginButton.setEnabled(true);
                            loginButton.setText("SIGN IN");
                            passwordField.setText("");
                        });
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    loadingLabel.setVisible(false);
                    messageLabel.setText("Database error: " + e.getMessage());
                    loginButton.setEnabled(true);
                    loginButton.setText("SIGN IN");
                });
            }
        }).start();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            new LoginFrame().setVisible(true);
        });
    }
}