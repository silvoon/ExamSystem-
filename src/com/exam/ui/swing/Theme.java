package com.exam.ui.swing;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import java.util.Collections;
import java.util.List;

/**
 * 图形界面统一主题：颜色、字体、按钮样式和全局 Swing 默认值。
 */
public final class Theme {

    public static final Color BG = new Color(0xF1F5F9);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x0F172A);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color BORDER = new Color(0xE2E8F0);
    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_DARK = new Color(0x1D4ED8);
    public static final Color PRIMARY_LIGHT = new Color(0xDBEAFE);
    public static final Color SUCCESS = new Color(0x16A34A);
    public static final Color SUCCESS_LIGHT = new Color(0xDCFCE7);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color DANGER_LIGHT = new Color(0xFEE2E2);
    public static final Color WARNING = new Color(0xD97706);
    public static final Color WARNING_LIGHT = new Color(0xFEF3C7);
    public static final Color HEADER_DARK = new Color(0x1E3A8A);
    public static final Color HEADER_LIGHT = new Color(0x2563EB);

    private static final String FONT_NAME = "Microsoft YaHei UI";
    private static final String MONO_NAME = "Consolas";

    private Theme() {
    }

    public static Font font(int style, int size) {
        return new Font(FONT_NAME, style, size);
    }

    public static Font mono(int style, int size) {
        return new Font(MONO_NAME, style, size);
    }

    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    /** 安装系统外观，并统一全局字体。 */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 系统外观不可用时退回 Swing 默认外观。
        }
        Font base = font(Font.PLAIN, 14);
        List<Object> keys = Collections.list(UIManager.getDefaults().keys());
        for (Object key : keys) {
            Object value = UIManager.get(key);
            if (value instanceof Font) {
                UIManager.put(key, base);
            }
        }
        UIManager.put("Label.font", base);
        UIManager.put("Button.font", font(Font.BOLD, 14));
        UIManager.put("TextField.font", font(Font.PLAIN, 15));
        UIManager.put("PasswordField.font", font(Font.PLAIN, 15));
        UIManager.put("TextArea.font", font(Font.PLAIN, 14));
        UIManager.put("ComboBox.font", font(Font.PLAIN, 14));
        UIManager.put("Spinner.font", font(Font.PLAIN, 14));
        UIManager.put("Table.font", font(Font.PLAIN, 13));
        UIManager.put("TableHeader.font", font(Font.BOLD, 13));
        UIManager.put("TabbedPane.font", font(Font.BOLD, 15));
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", font(Font.BOLD, 14));
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12));
        UIManager.put("TitledBorder.font", font(Font.BOLD, 14));
        UIManager.put("Table.showGrid", Boolean.FALSE);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 0));
        UIManager.put("Table.selectionBackground", PRIMARY_LIGHT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("TableHeader.background", new Color(0xF8FAFC));
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TableHeader.cellBorder", BorderFactory.createMatteBorder(
                0, 0, 1, 1, BORDER));
        UIManager.put("TabbedPane.selected", CARD);
        UIManager.put("TabbedPane.background", BG);
        UIManager.put("TabbedPane.contentBorderInsets", new Insets(0, 0, 0, 0));
        UIManager.put("TabbedPane.tabAreaInsets", new Insets(8, 12, 0, 12));
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("Panel.background", BG);
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
    }

    public static JButton primaryButton(String text) {
        return new FlatButton(text, PRIMARY, Color.WHITE, PRIMARY_DARK);
    }

    public static JButton secondaryButton(String text) {
        return new FlatButton(text, new Color(0xE2E8F0), TEXT, new Color(0xCBD5E1));
    }

    public static JButton dangerButton(String text) {
        return new FlatButton(text, DANGER, Color.WHITE, new Color(0xB91C1C));
    }

    public static JButton ghostButton(String text) {
        return new FlatButton(text, new Color(0x00000000, true), PRIMARY, PRIMARY_LIGHT);
    }

    public static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }
}
