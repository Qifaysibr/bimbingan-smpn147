package com.smpn147.bimbingan.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/** Sidebar navigasi utama aplikasi. */
public class SidebarPanel extends JPanel {

    private final Map<String, NavButton> buttons = new LinkedHashMap<>();
    private Consumer<String> navigateHandler;

    public SidebarPanel() {
        super(new BorderLayout());
        setBackground(Theme.NAVY);
        setOpaque(true);
        setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 100));
        setMinimumSize(new Dimension(Theme.SIDEBAR_WIDTH, 100));
        setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, Integer.MAX_VALUE));
        setBorder(new EmptyBorder(16, 12, 14, 12));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        addLeft(content, buildBrand());
        addLeft(content, Box.createVerticalStrut(6));

        addNav(content, "dashboard", "Dashboard", Icons.Type.GRID);
        addLeft(content, Box.createVerticalStrut(2));

        addNavLabel(content, "DATA MASTER");
        addNav(content, "siswa", "Data Siswa", Icons.Type.USERS);
        addNav(content, "kelas", "Data Kelas", Icons.Type.LAYERS);
        addNav(content, "guru", "Data Guru", Icons.Type.USER_CHECK);
        addNav(content, "perilaku", "Status Perilaku", Icons.Type.ACTIVITY);

        addNavLabel(content, "TRANSAKSI");
        addNav(content, "pencatatan", "Pencatatan Perilaku", Icons.Type.CLIPBOARD);
        addNav(content, "bimbingan", "Bimbingan Siswa", Icons.Type.MESSAGE);
        addNav(content, "sosiometri", "Sosiometri", Icons.Type.SHARE);
        addNav(content, "vote", "Vote Sosiometri", Icons.Type.USER_CHECK);

        addNavLabel(content, "VISUALISASI & LAPORAN");
        addNav(content, "diagram", "Diagram Sosiometri", Icons.Type.NETWORK);
        addNav(content, "laporan", "Laporan", Icons.Type.FILE);

        addLeft(content, Box.createVerticalGlue());

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(new MatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 18)));
        addLeft(bottom, Box.createVerticalStrut(8));
        NavButton logout = new NavButton("Logout", Icons.Type.LOGOUT, true);
        logout.addActionListener(e -> fire("logout"));
        addLeft(bottom, logout);

        add(content, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel buildBrand() {
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setBorder(new javax.swing.border.CompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(255, 255, 255, 20)),
                new EmptyBorder(2, 8, 14, 8)));
        brand.add(new AvatarLabel("147", 38, Theme.PRIMARY, Color.WHITE,
                new Color(255, 255, 255, 60)), BorderLayout.WEST);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        names.add(Ui.label("SMPN 147", 13.5, Font.BOLD, Color.WHITE));
        names.add(Box.createVerticalStrut(2));
        names.add(Ui.label("Aplikasi Bimbingan Siswa", 10, Font.PLAIN, Theme.NAV_ICON));
        brand.add(names, BorderLayout.CENTER);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        return brand;
    }

    private void addNavLabel(JPanel parent, String text) {
        JLabel label = Ui.label(text, 9, Font.BOLD, Theme.NAV_MUTED);
        label.setBorder(new EmptyBorder(12, 10, 5, 10));
        addLeft(parent, label);
    }

    private NavButton addNav(JPanel parent, String key, String text, Icons.Type icon) {
        NavButton button = new NavButton(text, icon);
        button.addActionListener(e -> fire(key));
        buttons.put(key, button);
        addLeft(parent, button);
        addLeft(parent, Box.createVerticalStrut(1));
        return button;
    }

    /** BoxLayout mencampur alignmentX anak; semua anak harus kiri agar penuh lebarnya. */
    private static void addLeft(JPanel parent, Component child) {
        if (child instanceof JComponent jc) {
            jc.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        parent.add(child);
    }

    private void fire(String key) {
        if (navigateHandler != null) {
            navigateHandler.accept(key);
        }
    }

    public void setNavigateHandler(Consumer<String> handler) {
        this.navigateHandler = handler;
    }

    public void setActive(String key) {
        buttons.forEach((k, button) -> button.setActive(k.equals(key)));
    }

    public NavButton getButton(String key) {
        return buttons.get(key);
    }
}
