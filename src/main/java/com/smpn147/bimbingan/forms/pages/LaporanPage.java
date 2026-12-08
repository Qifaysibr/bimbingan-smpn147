package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.CatatanPerilakuDao;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.model.Models.CatatanPerilaku;
import com.smpn147.bimbingan.model.Models.Kelas;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/** Halaman Laporan: filter, ringkasan, cetak, dan ekspor catatan perilaku. */
public class LaporanPage extends JPanel implements Page {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JComboBox<String> kelas = FormKit.combo("Semua kelas");
    private final JComboBox<String> kategori = FormKit.combo("Semua kategori", "POSITIF",
            "PEMANTAUAN");
    private final JTextField dari = FormKit.field();
    private final JTextField sampai = FormKit.field();
    private final JTextField kataKunci = FormKit.field();

    private final JLabel ringkasan = Ui.label("", 10.5, Font.PLAIN, Theme.MUTED);
    private final DefaultTableModel model = Ui.model(new String[]{"Tanggal", "NIS", "Siswa",
        "Kelas", "Status", "Jenis perilaku", "Deskripsi", "Tindak lanjut", "Guru"});
    private final JTable tabel = Ui.table(model, 30);

    private final List<CatatanPerilaku> data = new ArrayList<>();

    public LaporanPage() {
        setLayout(new BorderLayout(0, 12));
        setOpaque(true);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(16, 20, 16, 20));
        add(bangunFilter(), BorderLayout.NORTH);
        add(bangunTabel(), BorderLayout.CENTER);
    }

    private JComponent bangunFilter() {
        JPanel isi = new JPanel(new BorderLayout(0, 10));
        isi.setOpaque(false);

        FormKit.FormGrid grid = new FormKit.FormGrid(5);
        grid.add("Kelas", kelas);
        grid.add("Kategori", kategori);
        grid.add("Dari tanggal", dari);
        grid.add("Sampai tanggal", sampai);
        grid.add("Kata kunci siswa", kataKunci);

        AppButton tampilkan = FormKit.primary("Tampilkan", Icons.Type.SEARCH);
        tampilkan.addActionListener(e -> muat());
        AppButton reset = FormKit.soft("Reset", Icons.Type.REFRESH);
        reset.addActionListener(e -> {
            kataKunci.setText("");
            dari.setText("");
            sampai.setText("");
            kelas.setSelectedIndex(0);
            kategori.setSelectedIndex(0);
            muat();
        });
        AppButton cetak = FormKit.secondary("Cetak", Icons.Type.PRINTER);
        cetak.addActionListener(e -> cetak());
        AppButton ekspor = FormKit.secondary("Ekspor CSV", Icons.Type.DOWNLOAD);
        ekspor.addActionListener(e -> ekspor());

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        aksi.setOpaque(false);
        aksi.add(tampilkan);
        aksi.add(reset);
        aksi.add(cetak);
        aksi.add(ekspor);

        isi.add(grid, BorderLayout.CENTER);
        isi.add(aksi, BorderLayout.SOUTH);

        dari.setToolTipText("dd/MM/yyyy (boleh kosong)");
        sampai.setToolTipText("dd/MM/yyyy (boleh kosong)");

        return FormKit.card("Filter Laporan", Icons.Type.FILE,
                "Pilih rentang tanggal, kelas, dan kategori perilaku", isi);
    }

    private JComponent bangunTabel() {
        JPanel isi = new JPanel(new BorderLayout(0, 8));
        isi.setOpaque(false);

        com.smpn147.bimbingan.ui.RoundedPanel bungkus =
                new com.smpn147.bimbingan.ui.RoundedPanel(new BorderLayout());
        bungkus.setFillColor(Color.WHITE);
        bungkus.setBorderColor(Theme.BORDER);
        bungkus.setArc(8);
        var scroll = Ui.scroll(tabel);
        scroll.getViewport().setBackground(Color.WHITE);
        bungkus.add(scroll, BorderLayout.CENTER);

        isi.add(bungkus, BorderLayout.CENTER);
        isi.add(ringkasan, BorderLayout.SOUTH);
        return FormKit.card("Data Laporan Perilaku Siswa", Icons.Type.TABLE,
                "Klik Tampilkan untuk memuat data terbaru", isi);
    }

    private void muatReferensi() {
        try {
            Object dipilih = kelas.getSelectedItem();
            List<String> daftar = new ArrayList<>();
            daftar.add("Semua kelas");
            for (Kelas k : ReferensiDao.kelas()) {
                if (!daftar.contains(k.kode())) {
                    daftar.add(k.kode());
                }
            }
            kelas.removeAllItems();
            for (String k : daftar) {
                kelas.addItem(k);
            }
            if (dipilih != null) {
                CrudPageSupport.pilihCombo(kelas, dipilih);
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muat() {
        try {
            LocalDate awal = bacaTanggal(dari);
            LocalDate akhir = bacaTanggal(sampai);
            if (dariTidakValid || sampaiTidakValid) {
                return;
            }
            String kodeKelas = kelas.getSelectedItem() == null
                    || "Semua kelas".equals(kelas.getSelectedItem())
                            ? null : (String) kelas.getSelectedItem();
            String kat = kategori.getSelectedItem() == null
                    || "Semua kategori".equals(kategori.getSelectedItem())
                            ? null : (String) kategori.getSelectedItem();

            data.clear();
            data.addAll(CatatanPerilakuDao.cari(kataKunci.getText(), kodeKelas, kat, awal, akhir));
            model.setRowCount(0);
            int positif = 0;
            int pemantauan = 0;
            for (CatatanPerilaku c : data) {
                model.addRow(new Object[]{c.tanggal(), c.nis(), c.siswa(), c.kelas(), c.status(),
                    c.jenis(), c.deskripsi(), c.tindakLanjut(), c.guru()});
                if ("POSITIF".equals(c.kategori())) {
                    positif++;
                } else {
                    pemantauan++;
                }
            }
            ringkasan.setText("Total " + data.size() + " catatan  -  " + positif
                    + " positif  -  " + pemantauan + " pemantauan");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private boolean dariTidakValid;
    private boolean sampaiTidakValid;

    private LocalDate bacaTanggal(JTextField field) {
        dariTidakValid = false;
        sampaiTidakValid = false;
        String teks = field.getText().trim();
        if (teks.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(teks, TANGGAL);
        } catch (DateTimeParseException e) {
            CrudPageSupport.info(this, "Format tanggal harus dd/MM/yyyy (boleh dikosongkan).");
            field.requestFocus();
            if (field == dari) {
                dariTidakValid = true;
            } else {
                sampaiTidakValid = true;
            }
            return null;
        }
    }

    private void cetak() {
        try {
            java.awt.print.PrinterJob job = java.awt.print.PrinterJob.getPrinterJob();
            job.setJobName("Laporan Perilaku Siswa SMPN 147");
            if (job.printDialog()) {
                tabel.print(javax.swing.JTable.PrintMode.FIT_WIDTH, null, null, true, null, true);
                job.print();
            }
        } catch (Exception e) {
            CrudPageSupport.galat(this, new RuntimeException(
                    "Gagal mencetak laporan: " + e.getMessage(), e));
        }
    }

    private void ekspor() {
        if (data.isEmpty()) {
            CrudPageSupport.info(this, "Belum ada data untuk diekspor. Klik Tampilkan dulu.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan laporan sebagai CSV");
        chooser.setSelectedFile(new File("laporan-perilaku-smpn147.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try (PrintWriter penulis = new PrintWriter(file, StandardCharsets.UTF_8)) {
            penulis.println("Tanggal;NIS;Siswa;Kelas;Status;Jenis;Deskripsi;Tindak lanjut;Guru");
            for (CatatanPerilaku c : data) {
                penulis.println(String.join(";", aman(c.tanggal()), aman(c.nis()),
                        aman(c.siswa()), aman(c.kelas()), aman(c.status()), aman(c.jenis()),
                        aman(c.deskripsi()), aman(c.tindakLanjut()), aman(c.guru())));
            }
            CrudPageSupport.info(this, "Laporan disimpan di " + file.getAbsolutePath());
        } catch (IOException e) {
            CrudPageSupport.galat(this, new RuntimeException(
                    "Gagal menyimpan berkas: " + e.getMessage(), e));
        }
    }

    private static String aman(String nilai) {
        return nilai == null ? "" : nilai.replace(';', ',').replace('\n', ' ');
    }

    @Override
    public String title() {
        return "Laporan";
    }

    @Override
    public String subtitle() {
        return "Filter, cetak, dan ekspor laporan perilaku siswa.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muatReferensi();
        muat();
    }
}
