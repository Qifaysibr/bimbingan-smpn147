package com.smpn147.bimbingan.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/** Header atas: judul halaman, notifikasi, dan identitas pengguna. */
public class HeaderPanel extends JPanel {

    private final JLabel titleLabel;
    private final JLabel subtitleLabel;
    private final JLabel namaLabel;
    private final JLabel roleLabel;
    private final AvatarLabel avatar;

    public HeaderPanel() {
        super(new BorderLayout());
        setBackground(Theme.CARD);
        setOpaque(true);
        setPreferredSize(new Dimension(100, Theme.HEADER_HEIGHT));
        setMinimumSize(new Dimension(100, Theme.HEADER_HEIGHT));
        setBorder(new javax.swing.border.CompoundBorder(
                new MatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(0, 26, 0, 26)));

        JPanel left = new JPanel(new GridBagLayout());
        left.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titleLabel = Ui.label("Form Sosiometri", 19, Font.BOLD, Theme.TEXT);
        subtitleLabel = Ui.label("Kelola kegiatan sosiometri.", 11.5, Font.PLAIN, Theme.MUTED);
        titles.add(titleLabel);
        titles.add(Box.createVerticalStrut(3));
        titles.add(subtitleLabel);
        left.add(titles);
        add(left, BorderLayout.CENTER);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));

        right.add(new BellButton());
        right.add(Box.createHorizontalStrut(12));

        JPanel divider = new JPanel();
        divider.setOpaque(true);
        divider.setBackground(Theme.BORDER);
        divider.setPreferredSize(new Dimension(1, Theme.scaled(30)));
        divider.setMaximumSize(new Dimension(1, Theme.scaled(30)));
        right.add(divider);
        right.add(Box.createHorizontalStrut(12));

        avatar = new AvatarLabel("AP", 36, Theme.BLUE_TINT_2, Theme.PRIMARY_DARK, Theme.BLUE_BORDER);
        right.add(avatar);
        right.add(Box.createHorizontalStrut(9));

        JPanel userText = new JPanel();
        userText.setOpaque(false);
        userText.setLayout(new BoxLayout(userText, BoxLayout.Y_AXIS));
        namaLabel = Ui.label("Pengguna", 12, Font.BOLD, Theme.TEXT);
        roleLabel = Ui.label("Guru BK", 9.5, Font.PLAIN, Theme.MUTED);
        userText.add(namaLabel);
        userText.add(Box.createVerticalStrut(2));
        userText.add(roleLabel);
        right.add(userText);

        add(right, BorderLayout.EAST);
    }

    public void setPage(String title, String subtitle) {
        titleLabel.setText(title);
        subtitleLabel.setText(subtitle);
    }

    /** Tampilkan pengguna yang sedang login pada header. */
    public void setUser(String nama, String role) {
        namaLabel.setText(nama);
        roleLabel.setText(role);
        avatar.setText(inisial(nama));
    }

    private static String inisial(String nama) {
        if (nama == null || nama.isBlank()) {
            return "?";
        }
        String bersih = nama.replaceAll("(?i)^(dra|drs|dr|h|hj|s\\.pd|m\\.pd)\\.?\\s+", "").trim();
        String[] kata = bersih.split("\\s+");
        if (kata.length == 1) {
            return kata[0].substring(0, Math.min(2, kata[0].length())).toUpperCase();
        }
        return (kata[0].charAt(0) + "" + kata[1].charAt(0)).toUpperCase();
    }

    /** Tombol lonceng dengan titik notifikasi. */
    private static final class BellButton extends JButton {

        BellButton() {
            super(Icons.of(Icons.Type.BELL, Theme.MUTED, 16));
            setPreferredSize(new Dimension(Theme.scaled(34), Theme.scaled(34)));
            setMinimumSize(new Dimension(Theme.scaled(34), Theme.scaled(34)));
            setMaximumSize(new Dimension(Theme.scaled(34), Theme.scaled(34)));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setToolTipText("Notifikasi");
            setBorder(BorderFactory.createEmptyBorder());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.SOFT_BG : Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);

            Graphics2D badge = (Graphics2D) g.create();
            try {
                badge.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                badge.setColor(Color.WHITE);
                badge.fillOval(20, 5, 9, 9);
                badge.setColor(Theme.DANGER);
                badge.fillOval(22, 7, 5, 5);
            } finally {
                badge.dispose();
            }
        }
    }
}
