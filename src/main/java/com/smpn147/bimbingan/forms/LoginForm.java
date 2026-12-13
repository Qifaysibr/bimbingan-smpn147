package com.smpn147.bimbingan.forms;

import com.smpn147.bimbingan.auth.AuthService;
import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.config.AppConfig;
import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.Pengguna;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.AvatarLabel;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.PlaceholderTextField;
import com.smpn147.bimbingan.ui.RoundedPanel;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Halaman masuk aplikasi.
 *
 * <p>Verifikasi dilakukan di database Neon: kata sandi dicocokkan dengan hash
 * bcrypt pada {@code public.tb_akun}, lalu role diambil dari {@code public.tb_user}.</p>
 */
public class LoginForm extends JFrame {

    private final PlaceholderTextField emailField = new PlaceholderTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel pesan = Ui.label(" ", 10.5, Font.PLAIN, Theme.DANGER_DARK);
    private final JLabel statusKoneksi = Ui.label("Memeriksa koneksi database...", 10,
            Font.PLAIN, Theme.MUTED);
    private final AppButton tombolMasuk = new AppButton("Masuk", Icons.Type.LOCK,
            AppButton.Variant.PRIMARY);

    public LoginForm() {
        setTitle("Masuk - Aplikasi Bimbingan Siswa SMPN 147");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        double faktor = Theme.skala() / Theme.SKALA_MINIMUM;
        int lebar = (int) Math.min(Math.round(960 * faktor), 1200);
        int tinggi = (int) Math.min(Math.round(600 * faktor), 820);
        setSize(lebar, tinggi);
        setMinimumSize(new Dimension(Math.min(Theme.scaled(880), lebar),
                Math.min(Theme.scaled(560), tinggi)));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD);
        root.add(bangunPanelMerek(), BorderLayout.WEST);
        root.add(bangunPanelForm(), BorderLayout.CENTER);
        setContentPane(root);

        getRootPane().setDefaultButton(tombolMasuk);
        getRootPane().registerKeyboardAction(e -> konfirmasiKeluar(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        cekKoneksiLatar();
    }

    // ------------------------------------------------------------------ merek
    private JPanel bangunPanelMerek() {
        JPanel panel = new GradientPanel();
        panel.setLayout(new GridBagLayout());
        panel.setPreferredSize(new Dimension(Theme.scaled(400), 0));

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(new EmptyBorder(0, 40, 0, 40));

        JPanel barisLogo = new JPanel();
        barisLogo.setOpaque(false);
        barisLogo.setLayout(new BoxLayout(barisLogo, BoxLayout.X_AXIS));
        AvatarLabel logo = new AvatarLabel("147", 46, Theme.PRIMARY, Color.WHITE,
                new Color(255, 255, 255, 70));
        barisLogo.add(logo);
        barisLogo.add(Box.createHorizontalStrut(12));
        JPanel namaAplikasi = new JPanel();
        namaAplikasi.setOpaque(false);
        namaAplikasi.setLayout(new BoxLayout(namaAplikasi, BoxLayout.Y_AXIS));
        namaAplikasi.add(Ui.label("SMPN 147", 16, Font.BOLD, Color.WHITE));
        namaAplikasi.add(Ui.label("Jakarta Selatan", 10.5, Font.PLAIN, Theme.NAV_ICON));
        barisLogo.add(namaAplikasi);
        barisLogo.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(barisLogo);

        isi.add(Box.createVerticalStrut(46));
        JLabel judul = Ui.label("Aplikasi Bimbingan", 26, Font.BOLD, Color.WHITE);
        JLabel judul2 = Ui.label("Siswa", 26, Font.BOLD, Color.WHITE);
        judul.setAlignmentX(LEFT_ALIGNMENT);
        judul2.setAlignmentX(LEFT_ALIGNMENT);
        isi.add(judul);
        isi.add(judul2);

        JLabel sub = Ui.label("Bimbingan konseling, pencatatan perilaku, dan sosiometri "
                + "dalam satu aplikasi.", 11.5, Font.PLAIN, Theme.NAV_TEXT);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        sub.setBorder(new EmptyBorder(12, 0, 0, 0));
        isi.add(sub);

        isi.add(Box.createVerticalStrut(34));
        isi.add(barisFitur(Icons.Type.USERS, "Data siswa, kelas, dan guru"));
        isi.add(Box.createVerticalStrut(10));
        isi.add(barisFitur(Icons.Type.ACTIVITY, "Pencatatan perilaku dan bimbingan"));
        isi.add(Box.createVerticalStrut(10));
        isi.add(barisFitur(Icons.Type.NETWORK, "Sosiometri dan diagram hubungan sosial"));
        isi.add(Box.createVerticalStrut(10));
        isi.add(barisFitur(Icons.Type.FILE, "Laporan siap cetak"));

        panel.add(isi);
        return panel;
    }

    private JPanel barisFitur(Icons.Type ikon, String teks) {
        JPanel baris = new JPanel();
        baris.setOpaque(false);
        baris.setLayout(new BoxLayout(baris, BoxLayout.X_AXIS));
        baris.setAlignmentX(LEFT_ALIGNMENT);

        JLabel ikonLabel = new JLabel(Icons.of(ikon, Theme.LIGHT_BLUE, 15));
        ikonLabel.setAlignmentY(CENTER_ALIGNMENT);
        JLabel teksLabel = Ui.label(teks, 11, Font.PLAIN, Theme.NAV_TEXT);
        teksLabel.setAlignmentY(CENTER_ALIGNMENT);

        baris.add(ikonLabel);
        baris.add(Box.createHorizontalStrut(10));
        baris.add(teksLabel);
        baris.add(Box.createHorizontalGlue());
        baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.scaled(22)));
        return baris;
    }

    // ------------------------------------------------------------------- form
    private JPanel bangunPanelForm() {
        JPanel pembungkus = new JPanel(new GridBagLayout());
        pembungkus.setBackground(Theme.CARD);
        pembungkus.setBorder(new EmptyBorder(28, 48, 28, 48));

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));

        JLabel sambutan = Ui.label("Selamat datang kembali", 23, Font.BOLD, Theme.TEXT);
        JLabel penjelasan = Ui.label("Masuk untuk mengelola bimbingan dan perilaku siswa.",
                11.5, Font.PLAIN, Theme.MUTED);
        sambutan.setAlignmentX(LEFT_ALIGNMENT);
        penjelasan.setAlignmentX(LEFT_ALIGNMENT);
        penjelasan.setBorder(new EmptyBorder(6, 0, 0, 0));

        JPanel kolomEmail = kolom("Email", emailField, "nama@sekolah.sch.id");
        JPanel kolomSandi = kolom("Kata sandi", passwordField, null);

        AppButton masuk = tombolMasuk;
        masuk.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.scaled(38)));
        masuk.setPreferredSize(new Dimension(320, Theme.scaled(38)));
        masuk.setAlignmentX(LEFT_ALIGNMENT);
        masuk.addActionListener(e -> prosesMasuk());

        pesan.setAlignmentX(LEFT_ALIGNMENT);
        pesan.setBorder(new EmptyBorder(8, 0, 0, 0));
        statusKoneksi.setAlignmentX(LEFT_ALIGNMENT);
        statusKoneksi.setBorder(new EmptyBorder(10, 0, 0, 0));

        isi.add(sambutan);
        isi.add(penjelasan);
        isi.add(Box.createVerticalStrut(24));
        isi.add(kolomEmail);
        isi.add(Box.createVerticalStrut(12));
        isi.add(kolomSandi);
        isi.add(pesan);
        isi.add(Box.createVerticalStrut(10));
        isi.add(masuk);
        isi.add(statusKoneksi);
        isi.add(Box.createVerticalStrut(18));
        isi.add(kartuAkunDemo());

        pembungkus.add(isi);
        return pembungkus;
    }

    private JPanel kolom(String label, JComponent input, String placeholder) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.scaled(62)));

        JLabel judul = Ui.label(label, 9.5, Font.BOLD, Theme.SLATE_600);
        judul.setAlignmentX(LEFT_ALIGNMENT);
        judul.setBorder(new EmptyBorder(0, 0, 4, 0));

        input.setAlignmentX(LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.scaled(36)));
        input.setPreferredSize(new Dimension(340, Theme.scaled(36)));

        if (input instanceof PlaceholderTextField teks) {
            teks.setPlaceholder(placeholder == null ? "" : placeholder);
            teks.setLeadingIcon(null);
        }
        if (input instanceof JPasswordField sandi) {
            sandi.setFont(Theme.font(11.5, Font.PLAIN));
            sandi.setForeground(Theme.TEXT);
            sandi.setBackground(Color.WHITE);
            sandi.setCaretColor(Theme.PRIMARY);
            sandi.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    new EmptyBorder(5, 9, 5, 9)));
        }

        panel.add(judul);
        panel.add(input);
        return panel;
    }

    private JPanel kartuAkunDemo() {
        RoundedPanel kartu = new RoundedPanel(new BorderLayout());
        kartu.setFillColor(Theme.SOFT_BG);
        kartu.setBorderColor(Theme.SOFT_BORDER);
        kartu.setArc(8);
        kartu.setBorder(new EmptyBorder(10, 12, 10, 12));
        kartu.setAlignmentX(LEFT_ALIGNMENT);
        kartu.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.scaled(92)));

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.add(Ui.label("Akun demo", 9.5, Font.BOLD, Theme.SLATE_600));
        isi.add(Box.createVerticalStrut(4));
        isi.add(Ui.label("admin@bimbingan.test / admin123  (Admin)", 9.5, Font.PLAIN, Theme.MUTED));
        isi.add(Ui.label("rina@bimbingan.test / bk12345  (Guru BK)", 9.5, Font.PLAIN, Theme.MUTED));
        isi.add(Ui.label("siti@bimbingan.test / wali12345  (Wali Kelas)", 9.5, Font.PLAIN,
                Theme.MUTED));

        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    // ----------------------------------------------------------------- logika
    private void prosesMasuk() {
        String email = emailField.getText().trim();
        String sandi = new String(passwordField.getPassword());
        pesan.setText(" ");
        tombolMasuk.setEnabled(false);
        tombolMasuk.setText("Memeriksa...");

        new SwingWorker<Pengguna, Void>() {
            @Override
            protected Pengguna doInBackground() {
                return AuthService.login(email, sandi);
            }

            @Override
            protected void done() {
                tombolMasuk.setEnabled(true);
                tombolMasuk.setText("Masuk");
                try {
                    Pengguna user = get();
                    Session.mulai(user);
                    bukaAplikasi();
                } catch (Exception ex) {
                    Throwable akar = ex.getCause() == null ? ex : ex.getCause();
                    pesan.setText(akar.getMessage() == null
                            ? "Gagal masuk. Periksa koneksi database." : akar.getMessage());
                    passwordField.setText("");
                    passwordField.requestFocusInWindow();
                }
            }
        }.execute();
    }

    private void bukaAplikasi() {
        MainShell shell = new MainShell();
        shell.setVisible(true);
        dispose();
    }

    private void cekKoneksiLatar() {
        if (!AppConfig.terkonfigurasi()) {
            statusKoneksi.setForeground(Theme.WARNING_DARK);
            statusKoneksi.setText("Konfigurasi database belum ada: salin config/db.properties.example "
                    + "menjadi config/db.properties, atau jalankan `neon deploy` untuk membuat .env.local.");
            return;
        }
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return Db.cekKoneksi();
            }

            @Override
            protected void done() {
                try {
                    String galat = get();
                    if (galat == null) {
                        statusKoneksi.setForeground(Theme.SUCCESS_DARK);
                        statusKoneksi.setText("Terhubung ke database " + com.smpn147.bimbingan.config.AppConfig.modeKoneksi() + ".");
                    } else {
                        statusKoneksi.setForeground(Theme.DANGER_DARK);
                        statusKoneksi.setText(galat);
                    }
                } catch (Exception e) {
                    statusKoneksi.setForeground(Theme.DANGER_DARK);
                    statusKoneksi.setText("Gagal memeriksa koneksi database.");
                }
            }
        }.execute();
    }

    private void konfirmasiKeluar() {
        if (JOptionPane.showConfirmDialog(this, "Keluar dari aplikasi?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }

    // -------------------------------------------------------------- hias panel
    private static final class GradientPanel extends JPanel {

        GradientPanel() {
            setBackground(Theme.NAVY);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.NAVY, 0, getHeight(),
                        Theme.PRIMARY_DEEP));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillOval(-80, getHeight() - 200, 330, 330);
                g2.fillOval(getWidth() - 150, -100, 270, 270);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
