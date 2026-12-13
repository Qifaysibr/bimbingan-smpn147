package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JTextField;

/** Input teks dengan border membulat, placeholder, dan ikon opsional. */
public class PlaceholderTextField extends JTextField {

    private String placeholder;
    private Color fillColor = Color.WHITE;
    private Color borderColor = Theme.BORDER;
    private Icons.Type leadingIcon;
    private Icons.Type trailingIcon;
    private int arc = 7;

    public PlaceholderTextField() {
        this("");
    }

    public PlaceholderTextField(String text) {
        super(text);
        setFont(Theme.font(11, Font.PLAIN));
        setForeground(Theme.TEXT);
        setOpaque(false);
        setCaretColor(Theme.PRIMARY);
        setBorder(BorderFactory.createEmptyBorder(1, 10, 1, 10));
        setPreferredSize(new Dimension(120, Theme.scaled(32)));
        updateInsets();
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setLeadingIcon(Icons.Type icon) {
        this.leadingIcon = icon;
        updateInsets();
        repaint();
    }

    public void setTrailingIcon(Icons.Type icon) {
        this.trailingIcon = icon;
        updateInsets();
        repaint();
    }

    public void setReadOnlyLook() {
        setEditable(false);
        setFocusable(false);
        setFillColor(Theme.SOFT_BG);
        setForeground(Theme.MUTED);
        setCursor(Cursor.getDefaultCursor());
    }

    private void updateInsets() {
        int left = leadingIcon != null ? 30 : 10;
        int right = trailingIcon != null ? 30 : 10;
        setBorder(BorderFactory.createEmptyBorder(1, left, 1, right));
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        if (d.height < Theme.scaled(32)) {
            d.height = Theme.scaled(32);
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
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

            if (leadingIcon != null) {
                Icons.of(leadingIcon, Theme.SLATE_400, 14).paintIcon(this, g2, 9, (h - 14) / 2);
            }
            if (trailingIcon != null) {
                Icons.of(trailingIcon, Theme.SLATE_400, 14).paintIcon(this, g2, w - 23, (h - 14) / 2);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);

        if (placeholder != null && getText().isEmpty() && !isFocusOwner()) {
            Graphics2D placeholderGraphics = (Graphics2D) g.create();
            try {
                placeholderGraphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                placeholderGraphics.setColor(Theme.SLATE_400);
                placeholderGraphics.setFont(getFont());
                FontMetrics fm = placeholderGraphics.getFontMetrics();
                int x = leadingIcon != null ? 30 : 10;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                placeholderGraphics.drawString(placeholder, x, y);
            } finally {
                placeholderGraphics.dispose();
            }
        }
    }
}
