package com.pms.components;

import com.pms.utils.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Modern Button - With proper font support for emojis
 */
public class ModernButton extends JButton {

    private Color normalColor;
    private Color hoverColor;
    private Color textColor = Color.WHITE;
    private int cornerRadius = 8;

    public ModernButton(String text) {
        super(text);
        setupButton();
    }

    public ModernButton(String text, Icon icon) {
        super(text, icon);
        setupButton();
    }

    private void setupButton() {
        normalColor = Constants.PRIMARY_BLUE;
        hoverColor = Constants.DARK_BLUE;

        // Use Segoe UI for better emoji support
        setFont(new Font("Segoe UI", Font.BOLD, 14));
        setForeground(textColor);
        setBackground(normalColor);
        setBorder(new EmptyBorder(12, 24, 12, 24));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setOpaque(true);
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                setBackground(hoverColor);
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setBackground(normalColor);
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);

        g2.setColor(textColor);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int textWidth = fm.stringWidth(getText());
        int x = (getWidth() - textWidth) / 2;
        int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(getText(), x, y);

        g2.dispose();
    }

    public void setBackgroundColor(Color color) {
        this.normalColor = color;
        this.hoverColor = color.darker();
        setBackground(normalColor);
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        size.height = 45;
        return size;
    }
}