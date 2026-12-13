package com.smpn147.bimbingan.forms;

import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.forms.pages.BimbinganPage;
import com.smpn147.bimbingan.forms.pages.DashboardPage;
import com.smpn147.bimbingan.forms.pages.DiagramPage;
import com.smpn147.bimbingan.forms.pages.GuruPage;
import com.smpn147.bimbingan.forms.pages.KelasPage;
import com.smpn147.bimbingan.forms.pages.LaporanPage;
import com.smpn147.bimbingan.forms.pages.Page;
import com.smpn147.bimbingan.forms.pages.PencatatanPage;
import com.smpn147.bimbingan.forms.pages.SiswaPage;
import com.smpn147.bimbingan.forms.pages.SosiometriPage;
import com.smpn147.bimbingan.forms.pages.StatusPerilakuPage;
import com.smpn147.bimbingan.forms.pages.VoteSosiometriPage;
import com.smpn147.bimbingan.model.Models.Pengguna;
import com.smpn147.bimbingan.ui.HeaderPanel;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.NavButton;
import com.smpn147.bimbingan.ui.SidebarPanel;
import com.smpn147.bimbingan.ui.Theme;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/**
 * Jendela utama aplikasi: sidebar navigasi, header, dan area konten.
 *
 * <p>Halaman dimuat sesuai kebutuhan (lazy) agar aplikasi terbuka cepat dan
 * halaman yang tidak boleh diakses role tertentu tidak pernah dibuat.</p>
 */
public class MainShell extends JFrame {

    private final SidebarPanel sidebar = new SidebarPanel();
    private final HeaderPanel header = new HeaderPanel();
    private final CardLayout kartu = new CardLayout();
    private final JPanel konten = new JPanel(kartu);
    private final Map<String, Supplier<Page>> pabrik = new LinkedHashMap<>();
    private final Map<String, Page> cache = new LinkedHashMap<>();
    private String halamanAktif = "";

    public MainShell() {
        Pengguna pengguna = Session.pengguna();
        setTitle("Aplikasi Bimbingan Siswa SMPN 147"
                + (pengguna == null ? "" : " - " + pengguna.namaGuru()));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        // Jendela dibuka sesuai ukuran layar supaya UI yang sudah diskalakan
        // tetap terlihat besar dan proporsional saat dimaksimalkan.
        Rectangle batas = layarTersedia();
        double faktor = Theme.skala() / Theme.SKALA_MINIMUM;
        int lebar = (int) Math.min(Math.round(Theme.LEBAR_DESAIN * faktor), batas.width * 0.94);
        int tinggi = (int) Math.min(Math.round(Theme.TINGGI_DESAIN * faktor), batas.height * 0.92);
        setSize(lebar, tinggi);
        setMinimumSize(new Dimension(Math.min(Theme.scaled(1180), lebar),
                Math.min(Theme.scaled(700), tinggi)));
        setLocationRelativeTo(null);

        daftarkanHalaman();

        sidebar.setNavigateHandler(this::buka);
        konten.setBackground(Theme.BG);

        JPanel areaUtama = new JPanel(new BorderLayout());
        areaUtama.setBackground(Theme.BG);
        areaUtama.add(header, BorderLayout.NORTH);
        areaUtama.add(konten, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(sidebar, BorderLayout.WEST);
        add(areaUtama, BorderLayout.CENTER);

        if (pengguna != null) {
            header.setUser(pengguna.namaGuru(), pengguna.labelRole());
        }
        aturHakAkses();
        buka("dashboard");
    }

    private static Rectangle layarTersedia() {
        try {
            return GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        } catch (RuntimeException e) {
            return new Rectangle(0, 0, Theme.LEBAR_DESAIN, Theme.TINGGI_DESAIN);
        }
    }

    private void daftarkanHalaman() {
        pabrik.put("dashboard", DashboardPage::new);
        pabrik.put("siswa", SiswaPage::new);
        pabrik.put("kelas", KelasPage::new);
        pabrik.put("guru", GuruPage::new);
        pabrik.put("perilaku", StatusPerilakuPage::new);
        pabrik.put("pencatatan", PencatatanPage::new);
        pabrik.put("bimbingan", BimbinganPage::new);
        pabrik.put("sosiometri", SosiometriPage::new);
        pabrik.put("vote", VoteSosiometriPage::new);
        pabrik.put("diagram", DiagramPage::new);
        pabrik.put("laporan", LaporanPage::new);
    }

    /** Wali kelas tidak melihat Data Guru dan Bimbingan (catatan konseling). */
    private void aturHakAkses() {
        Pengguna pengguna = Session.pengguna();
        if (pengguna != null && pengguna.waliKelas()) {
            sembunyikan("guru");
            sembunyikan("bimbingan");
        }
    }

    private void sembunyikan(String key) {
        NavButton tombol = sidebar.getButton(key);
        if (tombol != null) {
            tombol.setVisible(false);
        }
    }

    /** Buka halaman berdasarkan key menu sidebar. */
    public void buka(String key) {
        if ("logout".equals(key)) {
            konfirmasiLogout();
            return;
        }
        Pengguna pengguna = Session.pengguna();
        if (pengguna != null && pengguna.waliKelas()
                && ("guru".equals(key) || "bimbingan".equals(key))) {
            JOptionPane.showMessageDialog(this,
                    "Halaman ini hanya untuk Administrator dan Guru BK.",
                    "Akses dibatasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Supplier<Page> pembuat = pabrik.get(key);
        if (pembuat == null) {
            return;
        }
        Page halaman = cache.get(key);
        if (halaman == null) {
            try {
                halaman = pembuat.get();
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(this,
                        "Halaman tidak dapat dibuka: " + e.getMessage(),
                        "Kesalahan", JOptionPane.ERROR_MESSAGE);
                return;
            }
            cache.put(key, halaman);
            konten.add(halaman.view(), key);
        }

        halamanAktif = key;
        kartu.show(konten, key);
        sidebar.setActive(key);
        header.setPage(halaman.title(), halaman.subtitle());
        try {
            halaman.refresh();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this,
                    "Gagal memuat data: " + e.getMessage(),
                    "Kesalahan database", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void konfirmasiLogout() {
        int pilih = JOptionPane.showConfirmDialog(this, "Keluar dari aplikasi?", "Logout",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (pilih == JOptionPane.YES_OPTION) {
            Session.akhiri();
            dispose();
            new LoginForm().setVisible(true);
        }
    }

    /** Muat ulang halaman yang sedang tampil (dipakai setelah perubahan data global). */
    public void muatUlang() {
        Page halaman = cache.get(halamanAktif);
        if (halaman != null) {
            halaman.refresh();
        }
    }
}
