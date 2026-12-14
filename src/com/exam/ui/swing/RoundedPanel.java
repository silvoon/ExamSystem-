package com.exam.ui.swing;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * 圆角卡片容器。
 */
public class RoundedPanel extends JPanel {

    private final Color fill;
    private final int radius;
    private Color borderColor;

    public RoundedPanel(LayoutManager layout, Color fill, int radius) {
        super(layout);
        this.fill = fill;
        this.radius = radius;
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout, Color fill) {
        this(layout, fill, 16);
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        g2.dispose();
        super.paintComponent(graphics);
        if (borderColor != null) {
            Graphics2D border = (Graphics2D) graphics.create();
            border.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            border.setColor(borderColor);
            border.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            border.dispose();
        }
    }
}
