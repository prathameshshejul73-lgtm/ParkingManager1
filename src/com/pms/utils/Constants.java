package com.pms.utils;

import java.awt.*;

/**
 * UI Constants - Complete with all required constants
 */
public class Constants {

    // ========== COLORS ==========
    public static final Color PRIMARY_BLUE = new Color(64, 128, 255);
    public static final Color DARK_BLUE = new Color(41, 98, 255);
    public static final Color LIGHT_BLUE = new Color(100, 149, 237);
    public static final Color SUCCESS_GREEN = new Color(76, 209, 55);
    public static final Color ERROR_RED = new Color(255, 71, 87);
    public static final Color WARNING_ORANGE = new Color(255, 193, 7);
    public static final Color ACCENT_COLOR = new Color(255, 107, 107);

    // Neutral colors
    public static final Color BACKGROUND_LIGHT = new Color(248, 249, 250);
    public static final Color CARD_WHITE = Color.WHITE;
    public static final Color BORDER_GRAY = new Color(233, 236, 239);
    public static final Color SIDEBAR_GRAY = new Color(248, 249, 250);

    // Text colors
    public static final Color TEXT_DARK = new Color(33, 37, 41);
    public static final Color TEXT_GRAY = new Color(108, 117, 125);
    public static final Color TEXT_LIGHT = new Color(173, 181, 189);
    public static final Color TEXT_WHITE = Color.WHITE;
    public static final Color TEXT_LINK = new Color(64, 128, 255);

    // ========== FONTS - Using Segoe UI for better emoji support ==========
    public static final Font FONT_PAGE_TITLE = new Font("Segoe UI", Font.BOLD, 24);
    public static final Font FONT_SECTION_TITLE = new Font("Segoe UI", Font.BOLD, 18);
    public static final Font FONT_SUBSECTION = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_VALUE = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 14); // ADDED
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 14);

    // ========== SPACING ==========
    public static final int SPACING_OUTER = 25;
    public static final int SPACING_CARD = 20;
    public static final int SPACING_SECTION = 20;
    public static final int SPACING_LABEL_FIELD = 6;
    public static final int SPACING_FIELD_NEXT = 15;
    public static final int SPACING_BUTTONS = 12;
    public static final int SPACING_GRID = 20;
    public static final int SPACING_MENU_ITEMS = 12;

    // ========== DIMENSIONS ==========
    public static final int SIDEBAR_WIDTH = 260;
    public static final int HEADER_HEIGHT = 70;
    public static final int BUTTON_HEIGHT = 45;
    public static final int INPUT_HEIGHT = 45;
    public static final int TABLE_ROW_HEIGHT = 32;
    public static final int BORDER_RADIUS = 8;
    public static final int BORDER_WIDTH = 1;
    public static final int BORDER_WIDTH_FOCUS = 2;
    public static final int WINDOW_WIDTH = 1440;
    public static final int WINDOW_HEIGHT = 900;

    // ========== ICONS - ADDED ALL MISSING ICONS ==========
    public static final String ICON_DASHBOARD = "📊";
    public static final String ICON_BOOKING = "📅";
    public static final String ICON_PARKING = "🅿️";
    public static final String ICON_REPORTS = "📈";
    public static final String ICON_PROBLEMS = "⚠️";
    public static final String ICON_ROLES = "👥";
    public static final String ICON_SETTINGS = "⚙️";
    public static final String ICON_LOGOUT = "🚪";
    public static final String ICON_SEARCH = "🔍";
    public static final String ICON_BELL = "🔔";      // ADDED
    public static final String ICON_USER = "👤";
    public static final String ICON_ENTRY = "🚗";
    public static final String ICON_EXIT = "🚙";
    public static final String ICON_EDIT = "✏️";
    public static final String ICON_DELETE = "🗑️";
    public static final String ICON_ADD = "➕";
    public static final String ICON_FILTER = "🔽";
    public static final String ICON_REFRESH = "⟳";

    // ========== HELPER METHODS ==========
    public static Color getAccentBlue() {
        return PRIMARY_BLUE;
    }

    public static Color getTextPrimary() {
        return TEXT_DARK;
    }

    public static Color getTextSecondary() {
        return TEXT_GRAY;
    }

    public static Color getBgCard() {
        return CARD_WHITE;
    }
}