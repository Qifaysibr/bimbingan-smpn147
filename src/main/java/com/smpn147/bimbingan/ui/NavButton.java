package com.smpn147.bimbingan.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;

/** Item menu sidebar dengan status aktif, ikon, dan badge opsional. */
public class NavButton extends JButton {

    private final Icons.Type iconType;
    private final boolean logoutStyle;
    private boolean active;
    private String badge;

    public NavButton(String text, Icons.Type iconType) {
        this(text, iconType, false);
    }

    public NavButton(String text, Icons.Type iconType, boolean logoutStyle) {
        super(text);
        this.iconType = iconType;
        this.logoutStyle = logoutStyle;
        setFont(Theme.font(12, Font.PLAIN));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setHorizontalAlignment(LEFT);
        setBorder(javax.swing.BorderFactory.createEmptyBorder());
        setAlignmentX(LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.scaled(33)));
        setPreferredSize(new Dimension(200, Theme.scaled(33)));
    }

    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    public boolean isActive() {
        return active;
    }

    public void setBadge(String badge) {
        this.badge = badge;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        d.height = Theme.scaled(33);
        return d;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            if (active) {
                g2.setColor(Theme.NAVY_ACTIVE);
                g2.fillRoundRect(0, 0, w, h, 7, 7);
                g2.setColor(Theme.LIGHT_BLUE);
                g2.fillRoundRect(0, 7, 3, h - 14, 3, 3);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(255, 255, 255, 12));
                g2.fillRoundRect(0, 0, w, h, 7, 7);
            }

            Color iconColor = active ? Color.WHITE : (logoutStyle ? new Color(0xFCA5A5) : Theme.NAV_ICON);
            Color textColor = active ? Color.WHITE : (logoutStyle ? new Color(0xFCA5A5) : Theme.NAV_TEXT);
            Font font = Theme.font(12, active ? Font.BOLD : Font.PLAIN);

            Icons.of(iconType, iconColor, 15).paintIcon(this, g2, 13, (h - 15) / 2);
            g2.setFont(font);
            g2.setColor(textColor);
            FontMetrics fm = g2.getFontMetrics();
            int baseline = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), 39, baseline);

            if (badge != null && !badge.isEmpty()) {
                g2.setFont(Theme.font(9, Font.BOLD));
                FontMetrics bfm = g2.getFontMetrics();
                int bw = Math.max(17, bfm.stringWidth(badge) + 10);
                int bh = 16;
                int bx = w - bw - 11;
                int by = (h - bh) / 2;
                g2.setColor(new Color(96, 165, 250, 46));
                g2.fillRoundRect(bx, by, bw, bh, bh, bh);
                g2.setColor(new Color(0xBFDBFE));
                int tw = bfm.stringWidth(badge);
                g2.drawString(badge, bx + (bw - tw) / 2, by + (bh - bfm.getHeight()) / 2 + bfm.getAscent());
            }

            if (active) {
                g2.setStroke(new BasicStroke(1f));
            }
        } finally {
            g2.dispose();
        }
    }
}
