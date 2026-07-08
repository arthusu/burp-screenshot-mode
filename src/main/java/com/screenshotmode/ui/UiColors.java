package com.screenshotmode.ui;

import javax.swing.UIManager;
import java.awt.Color;
import java.util.Locale;

/**
 * Theme-aware color palette. Values are pulled from {@link UIManager} on
 * each call to {@link #refreshFromTheme()} so the plugin follows Burp's
 * current Look &amp; Feel (FlatLaf light/dark).
 */
public final class UiColors {

    private UiColors() {}

    // Surface palette — names use a dark-theme "scale" convention but values
    // come from the active LAF so they adapt to whichever theme Burp uses.
    public static Color SURFACE_900 = new Color(0x12, 0x14, 0x18); // editor / deep bg
    public static Color SURFACE_800 = new Color(0x1c, 0x1f, 0x24); // panel bg
    public static Color SURFACE_700 = new Color(0x2a, 0x2e, 0x35); // chip / button
    public static Color SURFACE_600 = new Color(0x3a, 0x40, 0x48); // border
    public static Color SURFACE_400 = new Color(0x90, 0x95, 0x9d); // muted text
    public static Color SURFACE_200 = new Color(0xd6, 0xd9, 0xde); // strong text
    public static Color SURFACE_100 = new Color(0xe9, 0xeb, 0xee); // body text
    public static Color SURFACE_50  = new Color(0xf5, 0xf6, 0xf7); // selection fg
    public static Color AMBER_400   = new Color(0xfb, 0xbf, 0x24);

    // Syntax palette (recomputed by refreshFromTheme based on detected mode)
    public static Color SYN_METHOD;
    public static Color SYN_PATH;
    public static Color SYN_VERSION;
    public static Color SYN_HEADER_NAME;
    public static Color SYN_HEADER_VALUE;
    public static Color SYN_STATUS_2XX;
    public static Color SYN_STATUS_3XX;
    public static Color SYN_STATUS_4XX;
    public static Color SYN_STATUS_5XX;
    public static Color SYN_REASON;
    public static Color SYN_BODY_KEY;
    public static Color SYN_BODY_STRING;
    public static Color SYN_BODY_NUMBER;
    public static Color SYN_BODY_BOOL;

    static {
        refreshFromTheme();
    }

    public static synchronized void refreshFromTheme() {
        SURFACE_900 = lookup("TextArea.background", SURFACE_900);
        SURFACE_800 = lookup("Panel.background", SURFACE_800);
        SURFACE_700 = pickAny(new String[]{"Button.background", "TextField.background", "ComboBox.background"}, SURFACE_700);
        SURFACE_600 = pickAny(new String[]{"Component.borderColor", "Separator.foreground", "TitledBorder.titleColor"}, SURFACE_600);
        SURFACE_400 = pickAny(new String[]{"Label.disabledForeground", "TextField.inactiveForeground"}, SURFACE_400);
        SURFACE_100 = lookup("TextArea.foreground", SURFACE_100);
        SURFACE_200 = lookup("Label.foreground", SURFACE_100);
        SURFACE_50  = SURFACE_100;

        if (isDarkTheme()) {
            SYN_METHOD       = parseHex("#ff9e64", new Color(0xff, 0x9e, 0x64));
            SYN_PATH         = parseHex("#7dcfff", new Color(0x7d, 0xcf, 0xff));
            SYN_VERSION      = parseHex("#565f89", new Color(0x56, 0x5f, 0x89));
            SYN_HEADER_NAME  = parseHex("#bb9af7", new Color(0xbb, 0x9a, 0xf7));
            SYN_HEADER_VALUE = SURFACE_100;
            SYN_STATUS_2XX   = parseHex("#9ece6a", new Color(0x9e, 0xce, 0x6a));
            SYN_STATUS_3XX   = parseHex("#7aa2f7", new Color(0x7a, 0xa2, 0xf7));
            SYN_STATUS_4XX   = parseHex("#e0af68", new Color(0xe0, 0xaf, 0x68));
            SYN_STATUS_5XX   = parseHex("#f7768e", new Color(0xf7, 0x76, 0x8e));
            SYN_REASON       = SURFACE_200;
            SYN_BODY_KEY     = parseHex("#7dcfff", new Color(0x7d, 0xcf, 0xff));
            SYN_BODY_STRING  = parseHex("#9ece6a", new Color(0x9e, 0xce, 0x6a));
            SYN_BODY_NUMBER  = parseHex("#ff9e64", new Color(0xff, 0x9e, 0x64));
            SYN_BODY_BOOL    = parseHex("#bb9af7", new Color(0xbb, 0x9a, 0xf7));
        } else {
            SYN_METHOD       = new Color(0xa0, 0x40, 0x00);
            SYN_PATH         = new Color(0x00, 0x60, 0x80);
            SYN_VERSION      = new Color(0x70, 0x70, 0x80);
            SYN_HEADER_NAME  = new Color(0x6a, 0x1b, 0x9a);
            SYN_HEADER_VALUE = SURFACE_100;
            SYN_STATUS_2XX   = new Color(0x1b, 0x5e, 0x20);
            SYN_STATUS_3XX   = new Color(0x0d, 0x47, 0xa1);
            SYN_STATUS_4XX   = new Color(0xbf, 0x60, 0x00);
            SYN_STATUS_5XX   = new Color(0xb7, 0x1c, 0x1c);
            SYN_REASON       = SURFACE_200;
            SYN_BODY_KEY     = new Color(0x00, 0x60, 0x80);
            SYN_BODY_STRING  = new Color(0x0a, 0x6a, 0x1f);
            SYN_BODY_NUMBER  = new Color(0xa0, 0x40, 0x00);
            SYN_BODY_BOOL    = new Color(0x6a, 0x1b, 0x9a);
        }
    }

    public static boolean isDarkTheme() {
        Color bg = SURFACE_900;
        if (bg == null) return true;
        double brightness = (bg.getRed() * 0.299 + bg.getGreen() * 0.587 + bg.getBlue() * 0.114) / 255.0;
        return brightness < 0.5;
    }

    private static Color lookup(String key, Color fallback) {
        Color c = UIManager.getColor(key);
        return c != null ? c : fallback;
    }

    private static Color pickAny(String[] keys, Color fallback) {
        for (String k : keys) {
            Color c = UIManager.getColor(k);
            if (c != null) return c;
        }
        return fallback;
    }

    public static Color parseHex(String hex, Color fallback) {
        if (hex == null || hex.isEmpty()) return fallback;
        String s = hex.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() == 3) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 3; i++) {
                char c = s.charAt(i);
                sb.append(c).append(c);
            }
            s = sb.toString();
        }
        if (s.length() != 6 && s.length() != 8) return fallback;
        try {
            long v = Long.parseLong(s, 16);
            if (s.length() == 6) {
                return new Color((int) ((v >> 16) & 0xff), (int) ((v >> 8) & 0xff), (int) (v & 0xff));
            }
            return new Color((int) ((v >> 16) & 0xff), (int) ((v >> 8) & 0xff),
                    (int) (v & 0xff), (int) ((v >> 24) & 0xff));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    public static String toHex(Color c) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    public static Color withAlpha(Color base, int alpha) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha);
    }
}
