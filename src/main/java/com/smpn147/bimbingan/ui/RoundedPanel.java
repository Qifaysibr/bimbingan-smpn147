package com.smpn147.bimbingan.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.Color;
import javax.swing.JPanel;

/** JPanel dengan latar dan border membulat; dipakai untuk card, input, badge. */
public class RoundedPanel extends JPanel {

    private Color fillColor = Theme.CARD;
    private Color borderColor = Theme.BORDER;
    private int arc = 12;
    private boolean drawBorder = true;

    public RoundedPanel() {
        this(null);
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        this.drawBorder = borderColor != null;
        repaint();
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public int getArc() {
        return arc;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (fillColor != null) {
                g2.setColor(fillColor);
                g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
            if (drawBorder && borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
