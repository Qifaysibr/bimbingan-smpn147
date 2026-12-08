package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JLabel;

/** Avatar bulat berisi inisial. */
public class AvatarLabel extends JLabel {

    private final Color fill;
    private final Color textColor;
    private final Color ring;
    private final int diameter;

    public AvatarLabel(String initials, int diameter, Color fill, Color textColor) {
        this(initials, diameter, fill, textColor, null);
    }

    public AvatarLabel(String initials, int diameter, Color fill, Color textColor, Color ring) {
        super(initials);
        this.diameter = diameter;
        this.fill = fill;
        this.textColor = textColor;
        this.ring = ring;
        setPreferredSize(new Dimension(diameter, diameter));
        setMinimumSize(new Dimension(diameter, diameter));
        setMaximumSize(new Dimension(diameter, diameter));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillOval(1, 1, diameter - 2, diameter - 2);
            if (ring != null) {
                g2.setColor(ring);
                g2.drawOval(1, 1, diameter - 3, diameter - 3);
            }
            g2.setColor(textColor);
            g2.setFont(Theme.font(diameter * 0.34, Font.BOLD));
            FontMetrics fm = g2.getFontMetrics();
            int x = (diameter - fm.stringWidth(getText())) / 2;
            int y = (diameter - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), x, y);
        } finally {
            g2.dispose();
        }
    }
}
