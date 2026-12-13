package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;

/** Tombol modern dengan sudut membulat dan beberapa varian warna. */
public class AppButton extends JButton {

    public enum Variant {
        PRIMARY, SECONDARY, DANGER, SOFT, GHOST, SUCCESS, WARNING, PRIMARY_OUTLINE
    }

    private final Variant variant;
    private final boolean small;
    private final int arc = 7;
    private final Color background;
    private final Color hoverBackground;
    private final Color borderColor;

    public AppButton(String text, Icons.Type iconType, Variant variant) {
        this(text, iconType, variant, false);
    }

    public AppButton(String text, Icons.Type iconType, Variant variant, boolean small) {
        super(text);
        this.variant = variant;
        this.small = small;

        switch (variant) {
            case PRIMARY -> {
                background = Theme.PRIMARY;
                hoverBackground = Theme.PRIMARY_DARK;
                borderColor = null;
                setForeground(Color.WHITE);
            }
            case DANGER -> {
                background = Theme.RED_TINT;
                hoverBackground = Theme.RED_TINT_2;
                borderColor = Theme.RED_BORDER;
                setForeground(Theme.DANGER_DARK);
            }
            case SUCCESS -> {
                background = new Color(0x16A34A);
                hoverBackground = new Color(0x15803D);
                borderColor = null;
                setForeground(Color.WHITE);
            }
            case WARNING -> {
                background = new Color(0xF59E0B);
                hoverBackground = new Color(0xD97706);
                borderColor = null;
                setForeground(Color.WHITE);
            }
            case PRIMARY_OUTLINE -> {
                background = Color.WHITE;
                hoverBackground = Theme.BLUE_TINT;
                borderColor = Theme.PRIMARY;
                setForeground(Theme.PRIMARY);
            }
            case SOFT -> {
                background = Theme.BLUE_TINT;
                hoverBackground = Theme.BLUE_TINT_2;
                borderColor = Theme.BLUE_BORDER;
                setForeground(Theme.PRIMARY_DEEP);
            }
            case GHOST -> {
                background = null;
                hoverBackground = Theme.SLATE_100;
                borderColor = null;
                setForeground(Theme.MUTED);
            }
            default -> {
                background = Color.WHITE;
                hoverBackground = Theme.SOFT_BG;
                borderColor = Theme.BORDER;
                setForeground(Theme.SLATE_700);
            }
        }

        setFont(Theme.font(small ? 10.5 : 11, Font.BOLD));
        setIcon(iconType == null ? null : Icons.of(iconType, getForeground(), small ? 13 : 14));
        setIconTextGap(6);
        setHorizontalAlignment(SwingConstants.CENTER);
        setHorizontalTextPosition(SwingConstants.RIGHT);
        setVerticalTextPosition(SwingConstants.CENTER);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(0, 0, 0, 0));
        setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
    }

    public Variant getVariant() {
        return variant;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        int minHeight = Theme.scaled(small ? 28 : 32);
        if (d.height < minHeight) {
            d.height = minHeight;
        }
        return d;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Color fill = background;
            if (getModel().isPressed()) {
                fill = hoverBackground;
            } else if (getModel().isRollover() && hoverBackground != null) {
                fill = hoverBackground;
            }
            if (fill != null) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
