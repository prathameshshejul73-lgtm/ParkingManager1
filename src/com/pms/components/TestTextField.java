package com.pms.components;

import com.pms.utils.Constants;

import javax.swing.*;
import java.awt.*;

public class TestTextField {
    public static void main(String[] args) {
        // Create a window
        JFrame frame = new JFrame("Text Field Test");
        frame.setSize(500, 300);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new FlowLayout());

        // Regular text field with placeholder
        ModernTextField searchField = new ModernTextField(15);
        searchField.setPlaceholder("Search vehicles...");
        frame.add(searchField);

        // Another one for vehicle number
        ModernTextField vehicleField = new ModernTextField(15);
        vehicleField.setPlaceholder("Enter vehicle number");
        frame.add(vehicleField);

        // Add a button to test with
        ModernButton button = new ModernButton("Search");
        button.setBackgroundColor(Constants.PRIMARY_BLUE);
        frame.add(button);

        frame.setVisible(true);
    }
}