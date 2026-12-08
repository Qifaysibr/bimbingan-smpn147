package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.BimbinganDao;
import com.smpn147.bimbingan.dao.CatatanPerilakuDao;
import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.model.Models.Bimbingan;
import com.smpn147.bimbingan.model.Models.CatatanPerilaku;
import com.smpn147.bimbingan.model.Models.Siswa;
import com.smpn147.bimbingan.ui.AvatarLabel;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.RoundedPanel;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Dialog detail siswa: profil ringkas, riwayat perilaku, bimbingan, dan sosiometri. */
public class SiswaDetailDialog extends JDialog {

    public SiswaDetailDialog(JFrame induk, Siswa siswa) {
        super(induk, "Detail Siswa - " + siswa.nama(), true);
        setSize(900, 620);
        setMinimumSize(new Dimension(780, 520));
        setLocationRelativeTo(induk);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));
        root.add(bangunProfil(siswa), BorderLayout.NORTH);
        root.add(bangunTab(siswa), BorderLayout.CENTER);

        setContentPane(root);
    }

    private JComponent bangunProfil(Siswa siswa) {
        RoundedPanel kartu = new RoundedPanel(new BorderLayout(14, 0));
        kartu.setFillColor(Color.WHITE);
        kartu.setBorderColor(Theme.BORDER);
        kartu.setArc(10);
        kartu.setBorder(new EmptyBorder(14, 16, 14, 16));

        kartu.add(new AvatarLabel(inisial(siswa.nama()), 52, Theme.BLUE_TINT_2,
                Theme.PRIMARY_DARK, Theme.BLUE_BORDER), BorderLayout.WEST);

        JPanel tengah = Ui.vbox();
        tengah.add(Ui.label(siswa.nama(), 16, Font.BOLD, Theme.TEXT));
        JLabel sub = Ui.label("NIS " + siswa.nis() + "  -  NISN " + siswa.nisn()
                + "  -  Kelas " + siswa.kelas(), 10.5, Font.PLAIN, Theme.MUTED);
        sub.setBorder(new EmptyBorder(4, 0, 0, 0));
        tengah.add(sub);
        JPanel barisInfo = Ui.panel(null);
        barisInfo.setLayout(new javax.swing.BoxLayout(barisInfo, javax.swing.BoxLayout.X_AXIS));
        barisInfo.add(Ui.statusLabel(siswa.status()));
        barisInfo.add(Box.createHorizontalStrut(8));
        barisInfo.add(Ui.label("Jenis kelamin: " + siswa.jenisKelamin(), 10, Font.PLAIN,
                Theme.SLATE_600));
        barisInfo.setBorder(new EmptyBorder(8, 0, 0, 0));
        tengah.add(barisInfo);
        kartu.add(tengah, BorderLayout.CENTER);

        JPanel kanan = Ui.vbox();
        kanan.add(Ui.label("Tempat / tanggal lahir", 9, Font.BOLD, Theme.MUTED));
        kanan.add(Ui.label(siswa.tempatLahir() + ", "
                + (siswa.tanggalLahir() == null ? "-" : siswa.tanggalLahir().toString()),
                10.5, Font.PLAIN, Theme.TEXT));
        kanan.add(Box.createVerticalStrut(6));
        kanan.add(Ui.label("Telepon wali", 9, Font.BOLD, Theme.MUTED));
        kanan.add(Ui.label(siswa.noTeleponWali(), 10.5, Font.PLAIN, Theme.TEXT));
        kanan.add(Box.createVerticalStrut(6));
        kanan.add(Ui.label("Alamat", 9, Font.BOLD, Theme.MUTED));
        kanan.add(Ui.label(siswa.alamat(), 10.5, Font.PLAIN, Theme.TEXT));
        kartu.add(kanan, BorderLayout.EAST);
        return kartu;
    }

    private JComponent bangunTab(Siswa siswa) {
        JTabbedPane tab = new JTabbedPane();
        tab.setFont(Theme.font(11.5, Font.PLAIN));
        tab.addTab("Profil", ikon(Icons.Type.USER), panelProfil(siswa));
        tab.addTab("Perilaku", ikon(Icons.Type.ACTIVITY), panelPerilaku(siswa));
        tab.addTab("Bimbingan", ikon(Icons.Type.MESSAGE), panelBimbingan(siswa));
        tab.addTab("Sosiometri", ikon(Icons.Type.NETWORK), panelSosiometri(siswa));
        return tab;
    }

    private JComponent panelProfil(Siswa siswa) {
        JPanel isi = Ui.panel(new GridLayout(0, 2, 14, 10));
        isi.setBorder(new EmptyBorder(14, 14, 14, 14));
        tambahInfo(isi, "Nama lengkap", siswa.nama());
        tambahInfo(isi, "NIS", siswa.nis());
        tambahInfo(isi, "NISN", siswa.nisn());
        tambahInfo(isi, "Kelas", siswa.kelas());
        tambahInfo(isi, "Jenis kelamin", siswa.jenisKelamin());
        tambahInfo(isi, "Status siswa", siswa.status());
        tambahInfo(isi, "Tempat lahir", siswa.tempatLahir());
        tambahInfo(isi, "Tanggal lahir",
                siswa.tanggalLahir() == null ? "-" : siswa.tanggalLahir().toString());
        tambahInfo(isi, "Alamat", siswa.alamat());
        tambahInfo(isi, "No. telepon wali", siswa.noTeleponWali());
        return isi;
    }

    private JComponent panelPerilaku(Siswa siswa) {
        DefaultTableModel model = Ui.model(
                new String[]{"Tanggal", "Status", "Jenis", "Deskripsi", "Tindak lanjut", "Guru"});
        List<CatatanPerilaku> data = CatatanPerilakuDao.perSiswa(siswa.id());
        for (CatatanPerilaku c : data) {
            model.addRow(new Object[]{c.tanggal(), c.status(), c.jenis(), c.deskripsi(),
                c.tindakLanjut(), c.guru()});
        }
        return tabelTab(Ui.table(model, 30),
                data.size() + " catatan perilaku tercatat");
    }

    private JComponent panelBimbingan(Siswa siswa) {
        DefaultTableModel model = Ui.model(
                new String[]{"No", "Tanggal", "Jenis", "Tujuan", "Hasil", "Guru"});
        List<Bimbingan> data = BimbinganDao.perSiswa(siswa.id());
        for (Bimbingan b : data) {
            model.addRow(new Object[]{b.no(), b.tanggal(), b.jenis(), b.tujuan(), b.hasil(),
                b.guru()});
        }
        return tabelTab(Ui.table(model, 30),
                data.size() + " sesi bimbingan tercatat");
    }

    private JComponent panelSosiometri(Siswa siswa) {
        DefaultTableModel model = Ui.model(
                new String[]{"Kegiatan", "Tanggal", "Kriteria", "Dipilih sebanyak"});
        List<Object[]> data = SosiometriDao.riwayatSiswa(siswa.id());
        for (Object[] r : data) {
            model.addRow(new Object[]{r[0], r[1], r[2], r[3] + " kali"});
        }
        return tabelTab(Ui.table(model, 30),
                data.isEmpty() ? "Siswa belum pernah dipilih pada kegiatan sosiometri"
                        : "Riwayat dipilih teman pada kegiatan sosiometri");
    }

    private JComponent tabelTab(JTable tabel, String keterangan) {
        JPanel isi = new JPanel(new BorderLayout(0, 8));
        isi.setOpaque(true);
        isi.setBackground(Theme.CARD);
        isi.setBorder(new EmptyBorder(12, 12, 12, 12));

        RoundedPanel bungkus = new RoundedPanel(new BorderLayout());
        bungkus.setFillColor(Color.WHITE);
        bungkus.setBorderColor(Theme.BORDER);
        bungkus.setArc(8);
        JScrollPane scroll = Ui.scroll(tabel);
        scroll.getViewport().setBackground(Color.WHITE);
        bungkus.add(scroll, BorderLayout.CENTER);

        isi.add(bungkus, BorderLayout.CENTER);
        JLabel info = Ui.label(keterangan, 10, Font.PLAIN, Theme.MUTED);
        info.setBorder(new EmptyBorder(4, 2, 0, 0));
        isi.add(info, BorderLayout.SOUTH);
        return isi;
    }

    private void tambahInfo(JPanel induk, String label, String nilai) {
        RoundedPanel kotak = new RoundedPanel(new BorderLayout());
        kotak.setFillColor(Theme.SOFT_BG);
        kotak.setBorderColor(Theme.SOFT_BORDER);
        kotak.setArc(7);
        kotak.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel isi = Ui.vbox();
        isi.add(Ui.label(label, 9, Font.BOLD, Theme.MUTED));
        JLabel nilaiLabel = Ui.label(nilai == null || nilai.isBlank() ? "-" : nilai,
                11, Font.PLAIN, Theme.TEXT);
        nilaiLabel.setBorder(new EmptyBorder(3, 0, 0, 0));
        isi.add(nilaiLabel);
        kotak.add(isi, BorderLayout.CENTER);
        induk.add(kotak);
    }

    private static javax.swing.Icon ikon(Icons.Type tipe) {
        return Icons.of(tipe, Theme.PRIMARY, 14);
    }

    private static String inisial(String nama) {
        String[] kata = nama.trim().split("\\s+");
        if (kata.length == 1) {
            return kata[0].substring(0, Math.min(2, kata[0].length())).toUpperCase();
        }
        return (kata[0].charAt(0) + "" + kata[1].charAt(0)).toUpperCase();
    }
}
