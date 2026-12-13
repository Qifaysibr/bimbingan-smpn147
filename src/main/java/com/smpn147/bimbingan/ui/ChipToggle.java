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
import javax.swing.JToggleButton;

/** Chip pilihan (checkbox berbentuk pill) untuk kriteria sosiometri. */
public class ChipToggle extends JToggleButton {

    public ChipToggle(String text, boolean selected) {
        super(text, selected);
        setFont(Theme.font(10.5, Font.BOLD));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addItemListener(e -> repaint());
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 42, Theme.scaled(30));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean on = isSelected();
            Color fill = on ? Theme.BLUE_TINT : Color.WHITE;
            Color border = on ? Theme.BLUE_BORDER : Theme.BORDER;
            Color textColor = on ? Theme.PRIMARY_DEEP : Theme.SLATE_600;
            if (getModel().isRollover()) {
                fill = on ? Theme.BLUE_TINT_2 : Theme.SOFT_BG;
            }

            int w = getWidth();
            int h = getHeight();
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 7, 7);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 7, 7);

            int box = 13;
            int bx = 10;
            int by = (h - box) / 2;
            g2.setColor(on ? Theme.PRIMARY : Color.WHITE);
            g2.fillRoundRect(bx, by, box, box, 4, 4);
            g2.setColor(on ? Theme.PRIMARY : Theme.SLATE_300);
            g2.drawRoundRect(bx, by, box, box, 4, 4);

            if (on) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawPolyline(new int[]{bx + 3, bx + 6, bx + 10},
                        new int[]{by + 7, by + 10, by + 4}, 3);
            }

            FontMetrics fm = g2.getFontMetrics(getFont());
            int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(textColor);
            g2.setFont(getFont());
            g2.drawString(getText(), 30, textY);
        } finally {
            g2.dispose();
        }
    }
}
