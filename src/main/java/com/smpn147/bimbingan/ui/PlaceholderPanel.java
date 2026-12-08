package com.smpn147.bimbingan.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/** Halaman pengganti untuk menu yang belum termasuk dalam empat halaman mockup. */
public class PlaceholderPanel extends JPanel {

    private final JLabel iconLabel = new JLabel();
    private final JLabel titleLabel = Ui.label("Dashboard", 23, Font.BOLD, Theme.TEXT);
    private final JLabel subtitleLabel = Ui.label("Halaman belum tersedia.",
            11.5, Font.PLAIN, Theme.MUTED);
    private Consumer<String> navigateHandler;

    public PlaceholderPanel() {
        super(new GridBagLayout());
        setOpaque(true);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        CardPanel card = new CardPanel(new BorderLayout());
        card.setPreferredSize(new Dimension(540, 340));
        card.setMinimumSize(new Dimension(420, 300));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(30, 34, 30, 34));

        RoundedPanel iconTile = new RoundedPanel(new BorderLayout());
        iconTile.setFillColor(Theme.BLUE_TINT);
        iconTile.setBorderColor(Theme.BLUE_BORDER);
        iconTile.setArc(16);
        iconTile.setPreferredSize(new Dimension(64, 64));
        iconTile.setMinimumSize(new Dimension(64, 64));
        iconTile.setMaximumSize(new Dimension(64, 64));
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setVerticalAlignment(SwingConstants.CENTER);
        iconTile.add(iconLabel, BorderLayout.CENTER);
        iconTile.setAlignmentX(Component.CENTER_ALIGNMENT);

        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel note = Ui.label("Empat halaman utama aplikasi tetap dapat dibuka dari menu "
                + "Sosiometri, Diagram Sosiometri, Laporan, dan Data Siswa.",
                10, Font.PLAIN, Theme.SLATE_400);
        note.setAlignmentX(Component.CENTER_ALIGNMENT);
        note.setHorizontalAlignment(SwingConstants.CENTER);

        AppButton open = new AppButton("Buka Form Sosiometri", Icons.Type.SHARE,
                AppButton.Variant.PRIMARY);
        open.setAlignmentX(Component.CENTER_ALIGNMENT);
        open.addActionListener(e -> {
            if (navigateHandler != null) {
                navigateHandler.accept("sosiometri");
            }
        });

        content.add(iconTile);
        content.add(Box.createVerticalStrut(18));
        content.add(titleLabel);
        content.add(Box.createVerticalStrut(7));
        content.add(subtitleLabel);
        content.add(Box.createVerticalStrut(10));
        content.add(note);
        content.add(Box.createVerticalStrut(22));
        content.add(open);
        card.add(content, BorderLayout.CENTER);

        add(card);
        setContent("Dashboard", "Ringkasan aktivitas bimbingan siswa.", Icons.Type.GRID);
    }

    public void setNavigateHandler(Consumer<String> navigateHandler) {
        this.navigateHandler = navigateHandler;
    }

    public void setContent(String title, String subtitle, Icons.Type icon) {
        titleLabel.setText(title);
        subtitleLabel.setText(subtitle);
        iconLabel.setIcon(Icons.of(icon, Theme.PRIMARY, 30));
    }
}
