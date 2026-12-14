package com.exam.ui.swing;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 扁平圆角按钮。相比系统默认按钮，颜色和悬停状态更可控。
 */
public class FlatButton extends JButton {

    private final Color normal;
    private final Color foreground;
    private final Color hover;
    private final int radius;

    public FlatButton(String text, Color normal, Color foreground, Color hover) {
        this(text, normal, foreground, hover, 10);
    }

    public FlatButton(String text, Color normal, Color foreground, Color hover, int radius) {
        super(text);
        this.normal = normal;
        this.foreground = foreground;
        this.hover = hover;
        this.radius = radius;
        setFont(Theme.font(Font.BOLD, 14));
        setForeground(foreground);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(9, 18, 9, 18));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fill;
        if (!isEnabled()) {
            fill = new Color(0xE2E8F0);
        } else if (getModel().isPressed()) {
            fill = darken(hover, 0.12);
        } else if (getModel().isRollover()) {
            fill = hover;
        } else {
            fill = normal;
        }
        Color wantedForeground = isEnabled() ? foreground : new Color(0x94A3B8);
        if (!wantedForeground.equals(getForeground())) {
            setForeground(wantedForeground);
        }
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        g2.dispose();
        super.paintComponent(graphics);
    }

    private static Color darken(Color color, double ratio) {
        return new Color(
                Math.max(0, (int) (color.getRed() * (1 - ratio))),
                Math.max(0, (int) (color.getGreen() * (1 - ratio))),
                Math.max(0, (int) (color.getBlue() * (1 - ratio))),
                color.getAlpha());
    }
}
