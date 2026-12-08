package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Icon;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/** JTabbedPane dengan tab bar putih, underline biru, dan ikon berwarna. */
public class ModernTabbedPane extends JTabbedPane {

    private final List<Icons.Type> iconTypes = new ArrayList<>();
    private String tabNote;

    public ModernTabbedPane() {
        setFont(Theme.font(11.5, Font.BOLD));
        setForeground(Theme.MUTED);
        setBackground(Theme.CARD);
        setOpaque(false);
        setFocusable(false);
        setBorder(new EmptyBorder(0, 0, 0, 0));
        setTabLayoutPolicy(SCROLL_TAB_LAYOUT);
        setUI(new BasicTabbedPaneUI() {
            @Override
            protected int calculateTabHeight(int tabPlacement, int tabIndex, int fontHeight) {
                return 42;
            }

            @Override
            protected int calculateTabWidth(int tabPlacement, int tabIndex, FontMetrics metrics) {
                String title = getTitleAt(tabIndex);
                Icon icon = getIconAt(tabIndex);
                int width = metrics.stringWidth(title == null ? "" : title) + 32;
                if (icon != null) {
                    width += icon.getIconWidth() + 8;
                }
                return Math.max(94, width);
            }

            @Override
            protected void paintTabArea(Graphics g, int tabPlacement, int selectedIndex) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Theme.CARD);
                    g2.fillRoundRect(0, 0, getWidth() - 1, 42, 10, 10);
                    g2.setColor(Theme.BORDER);
                    g2.drawRoundRect(0, 0, getWidth() - 1, 42, 10, 10);
                } finally {
                    g2.dispose();
                }
                super.paintTabArea(g, tabPlacement, selectedIndex);
            }

            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                // latar tab transparan agar tab bar putih terlihat
            }

            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                if (isSelected) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    try {
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(Theme.PRIMARY);
                        g2.fillRoundRect(x + 10, y + h - 3, w - 20, 3, 3, 3);
                    } finally {
                        g2.dispose();
                    }
                }
            }

            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                // card konten digambar oleh panel di dalam setiap tab
            }

            @Override
            protected void paintFocusIndicator(Graphics g, int tabPlacement,
                    Rectangle[] rects, int tabIndex, Rectangle iconRect, Rectangle textRect,
                    boolean isSelected) {
                // tanpa fokus putus-putus
            }

            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font,
                    FontMetrics metrics, int tabIndex, String title, Rectangle textRect,
                    boolean isSelected) {
                g.setFont(font);
                g.setColor(isSelected ? Theme.PRIMARY : Theme.MUTED);
                int y = textRect.y + metrics.getAscent();
                g.drawString(title, textRect.x, y);
            }
        });
    }

    public void addPage(String title, Icons.Type iconType, Component component) {
        iconTypes.add(iconType);
        addTab(title, Icons.of(iconType, Theme.MUTED, 14), component);
        if (getTabCount() == 1) {
            setSelectedIndex(0);
        }
        refreshIcons();
    }

    private void refreshIcons() {
        for (int i = 0; i < getTabCount() && i < iconTypes.size(); i++) {
            setIconAt(i, Icons.of(iconTypes.get(i),
                    i == getSelectedIndex() ? Theme.PRIMARY : Theme.MUTED, 14));
        }
    }

    public void refreshTabIcons() {
        refreshIcons();
    }

    /** Teks kecil di ujung kanan tab bar. */
    public void setTabNote(String text) {
        this.tabNote = text;
        repaint();
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        if (tabNote == null || tabNote.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.font(9.5, Font.PLAIN));
            g2.setColor(Theme.SLATE_400);
            FontMetrics fm = g2.getFontMetrics();
            int x = getWidth() - fm.stringWidth(tabNote) - 16;
            int y = (42 - fm.getHeight()) / 2 + fm.getAscent();
            if (x > getTabCount() * 100) {
                g2.drawString(tabNote, x, y);
            }
        } finally {
            g2.dispose();
        }
    }
}
