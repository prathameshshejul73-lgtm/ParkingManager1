package com.pms.components;

import com.pms.utils.Constants;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

/**
 * Beautiful text field with placeholder text
 */
public class ModernTextField extends JTextField {

    private String placeholder;
    private Color borderColor = Constants.BORDER_GRAY;
    private Color focusBorderColor = Constants.PRIMARY_BLUE;

    public ModernTextField() {
        initialize();
    }

    public ModernTextField(int columns) {
        super(columns);
        initialize();
    }

    public ModernTextField(String text) {
        super(text);
        initialize();
    }

    private void initialize() {
        setFont(Constants.FONT_BODY);
        setForeground(Constants.TEXT_DARK);
        setBackground(Constants.CARD_WHITE);
        setCaretColor(Constants.PRIMARY_BLUE);

        Border lineBorder = new LineBorder(borderColor, 1, true);
        Border padding = new EmptyBorder(10, 15, 10, 15);
        setBorder(BorderFactory.createCompoundBorder(lineBorder, padding));

        setPreferredSize(new Dimension(200, Constants.INPUT_HEIGHT));

        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                Border lineBorder = new LineBorder(focusBorderColor, 2, true);
                Border padding = new EmptyBorder(10, 15, 10, 15);
                setBorder(BorderFactory.createCompoundBorder(lineBorder, padding));
                setBackground(new Color(240, 248, 255));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                Border lineBorder = new LineBorder(borderColor, 1, true);
                Border padding = new EmptyBorder(10, 15, 10, 15);
                setBorder(BorderFactory.createCompoundBorder(lineBorder, padding));
                setBackground(Constants.CARD_WHITE);
            }
        });
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (placeholder != null && getText().isEmpty() && !hasFocus()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Constants.TEXT_LIGHT);
            g2.setFont(getFont().deriveFont(Font.ITALIC));

            FontMetrics fm = g2.getFontMetrics();
            int x = getInsets().left;
            int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;

            g2.drawString(placeholder, x, y);
            g2.dispose();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        size.height = Constants.INPUT_HEIGHT;
        return size;
    }
}