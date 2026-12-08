package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JLabel;

/** Label pill untuk status, jumlah, atau penanda kecil. */
public class BadgeLabel extends JLabel {

    private final Color fill;
    private final Color textColor;
    private final Color borderColor;
    private final boolean dot;

    public BadgeLabel(String text, Color fill, Color textColor, Color borderColor) {
        this(text, fill, textColor, borderColor, false);
    }

    public BadgeLabel(String text, Color fill, Color textColor, Color borderColor, boolean dot) {
        super(text);
        this.fill = fill;
        this.textColor = textColor;
        this.borderColor = borderColor;
        this.dot = dot;
        setFont(Theme.font(9.5, Font.BOLD));
        setForeground(textColor);
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int width = fm.stringWidth(getText()) + (dot ? 18 : 0) + 16;
        int height = Math.max(20, fm.getHeight() + 6);
        return new Dimension(width, height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (fill != null) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
            }
            FontMetrics fm = g2.getFontMetrics(getFont());
            int textX = dot ? 15 : 8;
            int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
            if (dot) {
                g2.setColor(textColor);
                g2.fillOval(8, h / 2 - 2, 4, 4);
            }
            g2.setColor(textColor);
            g2.setFont(getFont());
            g2.drawString(getText(), textX, textY);
        } finally {
            g2.dispose();
        }
    }
}
