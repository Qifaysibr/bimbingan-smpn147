package com.smpn147.bimbingan.ui;

import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Label kecil di atas sebuah input. */
public class FieldBox extends JPanel {

    public FieldBox(String labelText, JComponent component) {
        this(labelText, component, 0);
    }

    public FieldBox(String labelText, JComponent component, int topGap) {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.CENTER_ALIGNMENT);

        if (topGap > 0) {
            add(Box.createVerticalStrut(topGap));
        }

        JLabel label = new JLabel(labelText);
        label.setFont(Theme.font(10.5, java.awt.Font.BOLD));
        label.setForeground(Theme.SLATE_600);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(label);
        add(Box.createVerticalStrut(5));

        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        if (component.getMaximumSize().width > 20000 || component instanceof javax.swing.JTextField
                || component instanceof javax.swing.JComboBox || component instanceof javax.swing.JPanel) {
            component.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                    Math.max(component.getPreferredSize().height, 0)));
        }
        add(component);
        setMaximumSize(new Dimension(Integer.MAX_VALUE,
                label.getPreferredSize().height + 5 + component.getPreferredSize().height + topGap));
        setBorder(BorderFactory.createEmptyBorder());
    }
}
