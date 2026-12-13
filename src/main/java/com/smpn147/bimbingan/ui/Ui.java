package com.smpn147.bimbingan.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;

/** Kumpulan helper untuk membangun tampilan Swing yang konsisten. */
public final class Ui {

    private Ui() {
    }

    public static JLabel label(String text, double px, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(px, style));
        label.setForeground(color);
        return label;
    }

    public static JLabel title(String text) {
        return label(text, 19, Font.BOLD, Theme.TEXT);
    }

    public static JLabel sub(String text) {
        return label(text, 10.5, Font.PLAIN, Theme.MUTED);
    }

    public static JPanel panel(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static JPanel vbox() {
        JPanel panel = panel(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    public static JPanel hbox(int gap) {
        JPanel panel = panel(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        if (gap > 0) {
            panel.add(Box.createHorizontalStrut(gap));
        }
        return panel;
    }

    public static JPanel padded(JComponent content, int top, int left, int bottom, int right) {
        JPanel panel = panel(new BorderLayout());
        panel.setBorder(new EmptyBorder(top, left, bottom, right));
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    public static JPanel cardHead(String title, Icons.Type icon, String subtitle, JComponent right) {
        JPanel head = panel(new BorderLayout(12, 0));
        head.setBorder(new javax.swing.border.CompoundBorder(
                new MatteBorder(0, 0, 1, 0, Theme.LINE),
                new EmptyBorder(12, 16, 10, 16)));

        JPanel left = vbox();
        JPanel titleRow = hbox(8);
        if (icon != null) {
            titleRow.add(iconTile(icon, 26, Theme.BLUE_TINT, Theme.PRIMARY, 7));
        }
        titleRow.add(label(title, 13.5, Font.BOLD, Theme.TEXT));
        left.add(titleRow);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel subtitleLabel = sub(subtitle);
            subtitleLabel.setBorder(new EmptyBorder(3, icon != null ? 34 : 0, 0, 0));
            left.add(subtitleLabel);
        }
        head.add(left, BorderLayout.CENTER);
        if (right != null) {
            head.add(right, BorderLayout.EAST);
        }
        return head;
    }

    public static JPanel iconTile(Icons.Type icon, int size, Color fill, Color iconColor, int arc) {
        RoundedPanel tile = new RoundedPanel(new BorderLayout());
        tile.setFillColor(fill);
        tile.setBorderColor(null);
        tile.setArc(arc);
        JLabel label = new JLabel(Icons.of(icon, iconColor, Math.max(12, (int) Math.round(size * 0.54))));
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVerticalAlignment(SwingConstants.CENTER);
        tile.add(label, BorderLayout.CENTER);
        tile.setPreferredSize(new Dimension(size, size));
        tile.setMinimumSize(new Dimension(size, size));
        tile.setMaximumSize(new Dimension(size, size));
        return tile;
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        if (view instanceof JTable table) {
            // JTable default viewport size selalu 450 x 400 sehingga card ikut membengkak.
            // Gunakan tinggi tabel sebenarnya agar layout card akurat.
            int contentHeight = table.getTableHeader().getPreferredSize().height
                    + table.getRowCount() * table.getRowHeight() + 2;
            scroll.setPreferredSize(new Dimension(450, Math.min(400, contentHeight)));
        }
        return scroll;
    }

    public static JTable table(TableModel model, int rowHeight) {
        JTable table = new JTable(model);
        styleTable(table, rowHeight);
        return table;
    }

    public static void styleTable(JTable table, int rowHeight) {
        table.setFont(Theme.font(10.5, Font.PLAIN));
        table.setForeground(Theme.SLATE_700);
        table.setBackground(Color.WHITE);
        table.setRowHeight(Theme.scaled(rowHeight));
        table.setShowGrid(false);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(Theme.BLUE_TINT_2);
        table.setSelectionForeground(Theme.TEXT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFocusable(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.setBorder(BorderFactory.createEmptyBorder());
        table.setDefaultRenderer(Object.class, textRenderer(SwingConstants.LEFT, false));

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);
        header.setPreferredSize(new Dimension(0, Theme.scaled(30)));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                    boolean focus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        t, value, selected, focus, row, column);
                label.setOpaque(true);
                label.setBackground(Theme.SOFT_BG);
                label.setForeground(Theme.MUTED);
                label.setFont(Theme.font(9, Font.BOLD));
                label.setHorizontalAlignment(SwingConstants.LEFT);
                label.setBorder(new javax.swing.border.CompoundBorder(
                        new MatteBorder(0, 0, 1, 0, Theme.BORDER),
                        new EmptyBorder(0, 10, 0, 10)));
                label.setText(value == null ? "" : String.valueOf(value).toUpperCase());
                return label;
            }
        });
    }

    public static DefaultTableCellRenderer textRenderer(int align, boolean bold) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, selected, focus, row, column);
                label.setBorder(new EmptyBorder(0, 10, 0, 10));
                label.setFont(Theme.font(10.5, bold ? Font.BOLD : Font.PLAIN));
                label.setForeground(selected ? Theme.TEXT : (bold ? Theme.TEXT : Theme.SLATE_700));
                return label;
            }
        };
        renderer.setHorizontalAlignment(align);
        return renderer;
    }

    public static JPanel statusBadge(String status) {
        JPanel panel = panel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.WEST;
        gc.weightx = 1;
        panel.add(statusLabel(status), gc);
        return panel;
    }

    public static BadgeLabel statusLabel(String status) {
        Color fill = Theme.SLATE_100;
        Color foreground = Theme.MUTED;
        Color border = Theme.SLATE_200;
        if ("Selesai".equals(status) || "Baik".equals(status) || "Aktif".equals(status)) {
            fill = Theme.GREEN_TINT;
            foreground = Theme.SUCCESS_DARK;
            border = Theme.GREEN_BORDER;
        } else if ("Berlangsung".equals(status)) {
            fill = Theme.BLUE_TINT;
            foreground = Theme.PRIMARY_DARK;
            border = Theme.BLUE_BORDER;
        } else if ("Perlu Perhatian".equals(status)) {
            fill = Theme.AMBER_TINT;
            foreground = Theme.WARNING_DARK;
            border = Theme.AMBER_BORDER;
        } else if ("Bermasalah".equals(status)) {
            fill = Theme.RED_TINT;
            foreground = Theme.DANGER_DARK;
            border = Theme.RED_BORDER;
        }
        return new BadgeLabel(status, fill, foreground, border, true);
    }

    public static JPanel badge(String text, Color fill, Color foreground, Color border) {
        JPanel panel = panel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.WEST;
        gc.weightx = 1;
        panel.add(new BadgeLabel(text, fill, foreground, border, true), gc);
        return panel;
    }

    public static TableCellRenderer statusRenderer() {
        return (table, value, selected, focus, row, column) -> {
            JPanel panel = panel(new GridBagLayout());
            GridBagConstraints gc = new GridBagConstraints();
            gc.anchor = GridBagConstraints.WEST;
            gc.weightx = 1;
            gc.insets = new Insets(0, 10, 0, 4);
            panel.add(statusLabel(String.valueOf(value)), gc);
            return panel;
        };
    }

    public static TableCellRenderer actionRenderer() {
        JPanel panel = panel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(0, 8, 0, 0);
        JPanel icons = hbox(4);
        icons.add(actionIcon(Icons.Type.EYE, "Lihat detail"));
        icons.add(actionIcon(Icons.Type.EDIT, "Ubah kegiatan"));
        icons.add(actionIcon(Icons.Type.TRASH, "Hapus kegiatan"));
        panel.add(icons, gc);
        return (table, value, selected, focus, row, column) -> panel;
    }

    private static JLabel actionIcon(Icons.Type type, String tooltip) {
        JLabel label = new JLabel(Icons.of(type, Theme.SLATE_500, 15));
        label.setToolTipText(tooltip);
        label.setPreferredSize(new Dimension(19, 19));
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    public static JPanel readOnlyField(String text, String trailingBadge) {
        RoundedPanel panel = new RoundedPanel(new BorderLayout(6, 0));
        panel.setFillColor(Theme.SOFT_BG);
        panel.setBorderColor(Theme.BORDER);
        panel.setArc(7);
        panel.setBorder(new EmptyBorder(1, 10, 1, 8));
        JLabel value = label(text, 11, Font.PLAIN, Theme.MUTED);
        panel.add(value, BorderLayout.CENTER);
        if (trailingBadge != null) {
            panel.add(new BadgeLabel(trailingBadge, Theme.BLUE_TINT, Theme.PRIMARY, null, false),
                    BorderLayout.EAST);
        }
        panel.setPreferredSize(new Dimension(120, 32));
        return panel;
    }

    public static JPanel hint(String text, int width) {
        RoundedPanel panel = new RoundedPanel(new BorderLayout(8, 0));
        panel.setFillColor(Theme.BLUE_TINT);
        panel.setBorderColor(Theme.BLUE_BORDER);
        panel.setArc(8);
        panel.setBorder(new EmptyBorder(7, 9, 7, 9));

        JLabel icon = new JLabel(Icons.of(Icons.Type.INFO, Theme.PRIMARY, 14));
        panel.add(icon, BorderLayout.WEST);

        javax.swing.JTextArea area = new javax.swing.JTextArea(text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(9.5, Font.PLAIN));
        area.setForeground(Theme.PRIMARY_DEEP);
        area.setBorder(null);
        area.setPreferredSize(new Dimension(width, 30));
        panel.add(area, BorderLayout.CENTER);
        return panel;
    }

    public static JPanel divider() {
        JPanel line = panel(null);
        line.setBackground(Theme.LINE);
        line.setOpaque(true);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        return line;
    }

    public static JPanel statTile(String value, String caption, Icons.Type icon,
            Color tileColor, Color iconColor) {
        RoundedPanel tile = new RoundedPanel(new BorderLayout(10, 0));
        tile.setFillColor(Theme.SOFT_BG);
        tile.setBorderColor(Theme.SOFT_BORDER);
        tile.setArc(8);
        tile.setBorder(new EmptyBorder(8, 10, 8, 10));

        tile.add(iconTile(icon, 30, tileColor, iconColor, 8), BorderLayout.WEST);

        JPanel texts = vbox();
        texts.add(label(value, 16, Font.BOLD, Theme.TEXT));
        texts.add(Box.createVerticalStrut(1));
        texts.add(label(caption, 9.5, Font.PLAIN, Theme.MUTED));
        tile.add(texts, BorderLayout.CENTER);
        return tile;
    }

    public static JPanel legendRow(Icon icon, String text) {
        JPanel row = panel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        row.add(new JLabel(icon));
        row.add(label(text, 9.5, Font.PLAIN, Theme.SLATE_600));
        return row;
    }

    public static Icon dot(Color color, boolean dashed) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (dashed) {
                        g2.setColor(Theme.SOFT_BG);
                        g2.fillOval(x, y, 8, 8);
                        g2.setColor(color);
                        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND,
                                BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 2f}, 0f));
                    } else {
                        g2.setColor(color);
                    }
                    g2.drawOval(x, y, 8, 8);
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return 9;
            }

            @Override
            public int getIconHeight() {
                return 9;
            }
        };
    }

    public static Icon line(Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x, y + 2, x + 17, y + 2);
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return 18;
            }

            @Override
            public int getIconHeight() {
                return 5;
            }
        };
    }

    public static JPanel roundedTable(JTable table) {
        RoundedPanel wrapper = new RoundedPanel(new BorderLayout());
        wrapper.setFillColor(Color.WHITE);
        wrapper.setBorderColor(Theme.BORDER);
        wrapper.setArc(8);
        wrapper.setBorder(new EmptyBorder(1, 1, 1, 1));
        JScrollPane scroll = scroll(table);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(Color.WHITE);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    public static DefaultTableModel model(String[] columns) {
        return new DefaultTableModel(new Object[0][0], columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
