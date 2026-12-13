package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;

/** JComboBox dengan tampilan membulat dan chevron sendiri. */
public class RoundedComboBox<E> extends JComboBox<E> {

    private int arc = 7;

    public RoundedComboBox(E[] items) {
        super(items);
        setFont(Theme.font(11, Font.PLAIN));
        setForeground(Theme.TEXT);
        setBackground(Color.WHITE);
        setOpaque(false);
        setFocusable(false);
        setBorder(BorderFactory.createEmptyBorder(1, 10, 1, 30));
        setPreferredSize(new Dimension(140, Theme.scaled(32)));
        setMaximumRowCount(8);

        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                label.setFont(Theme.font(11, Font.PLAIN));
                label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                if (isSelected) {
                    label.setBackground(Theme.BLUE_TINT);
                    label.setForeground(Theme.PRIMARY_DEEP);
                } else {
                    label.setBackground(Color.WHITE);
                    label.setForeground(Theme.TEXT);
                }
                return label;
            }
        });

        setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(0, 0));
                button.setVisible(false);
                return button;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // latar digambar oleh paintComponent milik combo
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
                ListCellRenderer<Object> renderer = comboBox.getRenderer();
                Component c = renderer.getListCellRendererComponent(
                        listBox, comboBox.getSelectedItem(), -1, false, false);
                if (c instanceof JComponent jc) {
                    jc.setOpaque(false);
                }
                currentValuePane.paintComponent(g, c, comboBox,
                        bounds.x, bounds.y, bounds.width, bounds.height, false);
            }
        });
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
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(isPopupVisible() ? Theme.BLUE_BORDER : Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            Icons.of(Icons.Type.CHEVRON_DOWN, Theme.SLATE_400, 13)
                    .paintIcon(this, g2, getWidth() - 24, (getHeight() - 13) / 2);
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
