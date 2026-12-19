package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.dao.BimbinganDao;
import com.smpn147.bimbingan.dao.CatatanPerilakuDao;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.dao.SiswaDao;
import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.model.Models.Bimbingan;
import com.smpn147.bimbingan.model.Models.CatatanPerilaku;
import com.smpn147.bimbingan.model.Models.HasilSosiometri;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import com.smpn147.bimbingan.model.Models.Kelas;
import com.smpn147.bimbingan.model.Models.Pengguna;
import com.smpn147.bimbingan.model.Models.Siswa;
import com.smpn147.bimbingan.report.IdentitasSekolah;
import com.smpn147.bimbingan.report.LaporanBimbinganCetak;
import com.smpn147.bimbingan.report.LaporanPerilakuCetak;
import com.smpn147.bimbingan.report.LaporanSiswaCetak;
import com.smpn147.bimbingan.report.LaporanSosiometriCetak;
import com.smpn147.bimbingan.report.LaporanTabelCetak;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.util.Locale;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Halaman Laporan: empat jenis laporan resmi berkop surat dan bertanda tangan
 * Kepala Sekolah (perilaku, bimbingan, data siswa, dan rekap sosiometri),
 * lengkap dengan filter, ringkasan, dan ekspor CSV.
 */
public class LaporanPage extends JPanel implements Page {

    private static final String PERILAKU = "Perilaku Siswa";
    private static final String BIMBINGAN = "Bimbingan Siswa";
    private static final String SISWA = "Data Siswa";
    private static final String SOSIOMETRI = "Rekap Sosiometri";
    private static final String[] JENIS = {PERILAKU, BIMBINGAN, SISWA, SOSIOMETRI};

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TANGGAL_PANJANG =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"));

    private final JComboBox<String> jenis = FormKit.combo(JENIS);
    private final JComboBox<String> kelas = FormKit.combo("Semua kelas");
    private final JComboBox<String> kategori = FormKit.combo("Semua kategori", "POSITIF",
            "PEMANTAUAN");
    private final JComboBox<KegiatanSosiometri> kegiatan =
            FormKit.combo(new ArrayList<KegiatanSosiometri>());
    private final JTextField dari = FormKit.field();
    private final JTextField sampai = FormKit.field();
    private final JTextField kataKunci = FormKit.field();

    private JComponent kotakKategori;
    private JComponent kotakKegiatan;
    private JComponent kotakDari;
    private JComponent kotakSampai;
    private JComponent kotakKelas;
    private JComponent kotakKunci;

    private final JLabel ringkasan = Ui.label("", 10.5, Font.PLAIN, Theme.MUTED);
    private final DefaultTableModel model = Ui.model(new String[]{"Tanggal", "NIS", "Siswa",
        "Kelas", "Status", "Jenis perilaku", "Deskripsi", "Tindak lanjut", "Guru"});
    private final JTable tabel = Ui.table(model, 30);

    private final List<CatatanPerilaku> dataPerilaku = new ArrayList<>();
    private final List<Bimbingan> dataBimbingan = new ArrayList<>();
    private final List<Siswa> dataSiswa = new ArrayList<>();
    private final List<HasilSosiometri> dataSosiometri = new ArrayList<>();
    private KegiatanSosiometri kegiatanTerpilih;

    private boolean dariTidakValid;
    private boolean sampaiTidakValid;

    public LaporanPage() {
        setLayout(new BorderLayout(0, 12));
        setOpaque(true);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(16, 20, 16, 20));
        add(bangunFilter(), BorderLayout.NORTH);
        add(bangunTabel(), BorderLayout.CENTER);

        kegiatan.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean terpilih, boolean fokus) {
                super.getListCellRendererComponent(list, value, index, terpilih, fokus);
                if (value instanceof KegiatanSosiometri k) {
                    setText(k.nama() + " - " + k.kelas() + " (" + k.tanggal() + ")");
                }
                return this;
            }
        });
        jenis.addActionListener(e -> {
            terapkanJenis();
            muat();
        });
        terapkanJenis();
    }

    private JComponent bangunFilter() {
        JPanel isi = new JPanel(new BorderLayout(0, 10));
        isi.setOpaque(false);

        FormKit.FormGrid grid = new FormKit.FormGrid(4);
        grid.add("Jenis laporan", jenis);
        JLabel labelKelas = grid.add("Kelas", kelas);
        JLabel labelKategori = grid.add("Kategori", kategori);
        JLabel labelKegiatan = grid.add("Kegiatan sosiometri", kegiatan);
        JLabel labelDari = grid.add("Dari tanggal", dari);
        JLabel labelSampai = grid.add("Sampai tanggal", sampai);
        JLabel labelKunci = grid.add("Kata kunci", kataKunci);

        kotakKelas = (JComponent) labelKelas.getParent();
        kotakKategori = (JComponent) labelKategori.getParent();
        kotakKegiatan = (JComponent) labelKegiatan.getParent();
        kotakDari = (JComponent) labelDari.getParent();
        kotakSampai = (JComponent) labelSampai.getParent();
        kotakKunci = (JComponent) labelKunci.getParent();

        AppButton tampilkan = FormKit.primary("Tampilkan", Icons.Type.SEARCH);
        tampilkan.addActionListener(e -> muat());
        AppButton reset = FormKit.soft("Reset", Icons.Type.REFRESH);
        reset.addActionListener(e -> {
            kataKunci.setText("");
            dari.setText("");
            sampai.setText("");
            kelas.setSelectedIndex(0);
            kategori.setSelectedIndex(0);
            if (kegiatan.getItemCount() > 0) {
                kegiatan.setSelectedIndex(0);
            }
            muat();
        });
        AppButton cetak = FormKit.secondary("Cetak", Icons.Type.PRINTER);
        cetak.addActionListener(e -> cetak());
        AppButton pdf = FormKit.secondary("Ekspor PDF", Icons.Type.FILE);
        pdf.addActionListener(e -> eksporPdf());
        AppButton ekspor = FormKit.secondary("Ekspor CSV", Icons.Type.DOWNLOAD);
        ekspor.addActionListener(e -> ekspor());

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        aksi.setOpaque(false);
        aksi.add(tampilkan);
        aksi.add(reset);
        aksi.add(cetak);
        aksi.add(pdf);
        aksi.add(ekspor);

        isi.add(grid, BorderLayout.CENTER);
        isi.add(aksi, BorderLayout.SOUTH);

        dari.setToolTipText("dd/MM/yyyy (boleh kosong)");
        sampai.setToolTipText("dd/MM/yyyy (boleh kosong)");
        kataKunci.setToolTipText("Nama/NIS siswa atau nomor bimbingan (boleh kosong)");

        return FormKit.card("Filter Laporan", Icons.Type.FILE,
                "Pilih jenis laporan lalu atur filter yang tersedia", isi);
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
        return FormKit.card("Data Laporan", Icons.Type.TABLE,
                "Tampilan mengikuti jenis laporan yang dipilih", isi);
    }

    /** Tampilkan hanya filter yang dipakai jenis laporan aktif. */
    private void terapkanJenis() {
        String j = jenis();
        boolean perilaku = PERILAKU.equals(j);
        boolean bimbingan = BIMBINGAN.equals(j);
        boolean sosiometri = SOSIOMETRI.equals(j);

        kotakKategori.setVisible(perilaku);
        kotakKelas.setVisible(!sosiometri);
        kotakKegiatan.setVisible(sosiometri);
        kotakDari.setVisible(perilaku || bimbingan);
        kotakSampai.setVisible(perilaku || bimbingan);
        kotakKunci.setVisible(!sosiometri);
        revalidate();
        repaint();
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

        try {
            Object dipilih = kegiatan.getSelectedItem();
            kegiatan.removeAllItems();
            for (KegiatanSosiometri k : SosiometriDao.semua()) {
                kegiatan.addItem(k);
            }
            if (dipilih instanceof KegiatanSosiometri lama) {
                for (int i = 0; i < kegiatan.getItemCount(); i++) {
                    if (kegiatan.getItemAt(i).id() == lama.id()) {
                        kegiatan.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muat() {
        try {
            dariTidakValid = false;
            sampaiTidakValid = false;
            LocalDate awal = bacaTanggal(dari);
            LocalDate akhir = bacaTanggal(sampai);
            if (dariTidakValid || sampaiTidakValid) {
                return;
            }
            switch (jenis()) {
                case BIMBINGAN -> muatBimbingan(awal, akhir);
                case SISWA -> muatSiswa();
                case SOSIOMETRI -> muatSosiometri();
                default -> muatPerilaku(awal, akhir);
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muatPerilaku(LocalDate awal, LocalDate akhir) {
        String kodeKelas = kodeKelas();
        String kat = "Semua kategori".equals(kategori.getSelectedItem())
                ? null : (String) kategori.getSelectedItem();

        dataPerilaku.clear();
        dataPerilaku.addAll(CatatanPerilakuDao.cari(kataKunci.getText(), kodeKelas, kat,
                awal, akhir));
        List<Object[]> baris = new ArrayList<>();
        int positif = 0;
        for (CatatanPerilaku c : dataPerilaku) {
            baris.add(new Object[]{c.tanggal(), c.nis(), c.siswa(), c.kelas(), c.status(),
                c.jenis(), c.deskripsi(), c.tindakLanjut(), c.guru()});
            if ("POSITIF".equals(c.kategori())) {
                positif++;
            }
        }
        isiTabel(new String[]{"Tanggal", "NIS", "Siswa", "Kelas", "Status",
            "Jenis perilaku", "Deskripsi", "Tindak lanjut", "Guru"}, baris);
        ringkasan.setText("Total " + dataPerilaku.size() + " catatan  -  " + positif
                + " positif  -  " + (dataPerilaku.size() - positif) + " pemantauan");
    }

    private void muatBimbingan(LocalDate awal, LocalDate akhir) {
        String kode = kodeKelas();
        dataBimbingan.clear();
        for (Bimbingan b : BimbinganDao.cari(kataKunci.getText(), null)) {
            if (kode != null && !kode.equals(b.kelas())) {
                continue;
            }
            LocalDate tanggal = tanggalDatabase(b.tanggal());
            if (awal != null && (tanggal == null || tanggal.isBefore(awal))) {
                continue;
            }
            if (akhir != null && (tanggal == null || tanggal.isAfter(akhir))) {
                continue;
            }
            dataBimbingan.add(b);
        }
        List<Object[]> baris = new ArrayList<>();
        for (Bimbingan b : dataBimbingan) {
            baris.add(new Object[]{b.tanggal(), b.no(), b.nis(), b.siswa(), b.kelas(),
                b.jenis(), b.guru(), b.tujuan(), b.tindakLanjut()});
        }
        isiTabel(new String[]{"Tanggal", "No. bimbingan", "NIS", "Siswa", "Kelas", "Jenis",
            "Guru", "Tujuan", "Tindak lanjut"}, baris);
        ringkasan.setText("Total " + dataBimbingan.size() + " sesi bimbingan");
    }

    private void muatSiswa() {
        String kode = kodeKelas();
        dataSiswa.clear();
        for (Siswa s : SiswaDao.cari(kataKunci.getText())) {
            if (kode != null && !kode.equals(s.kelas())) {
                continue;
            }
            dataSiswa.add(s);
        }
        List<Object[]> baris = new ArrayList<>();
        for (Siswa s : dataSiswa) {
            baris.add(new Object[]{s.nis(), s.nisn(), s.nama(), s.jenisKelamin(),
                s.kelas(), s.status(), s.noTeleponWali()});
        }
        isiTabel(new String[]{"NIS", "NISN", "Nama siswa", "JK", "Kelas", "Status",
            "No. telepon wali"}, baris);
        ringkasan.setText("Total " + dataSiswa.size() + " siswa");
    }

    private void muatSosiometri() {
        Object dipilih = kegiatan.getSelectedItem();
        kegiatanTerpilih = dipilih instanceof KegiatanSosiometri k ? k : null;
        dataSosiometri.clear();
        if (kegiatanTerpilih != null) {
            dataSosiometri.addAll(SosiometriDao.hasil(kegiatanTerpilih.id()));
        }
        List<Object[]> baris = new ArrayList<>();
        int nomor = 1;
        for (HasilSosiometri h : dataSosiometri) {
            baris.add(new Object[]{nomor++, h.nis(), h.nama(), h.kelas(), h.kriteria(),
                h.jumlahDipilih()});
        }
        isiTabel(new String[]{"No", "NIS", "Nama siswa", "Kelas", "Kriteria",
            "Jumlah dipilih"}, baris);
        if (kegiatanTerpilih == null) {
            ringkasan.setText("Belum ada kegiatan sosiometri. Tambahkan di menu Sosiometri.");
        } else {
            ringkasan.setText("Kegiatan: " + kegiatanTerpilih.nama() + "  -  "
                    + dataSosiometri.size() + " peserta");
        }
    }

    private void isiTabel(String[] kolom, List<Object[]> baris) {
        model.setColumnIdentifiers(kolom);
        model.setRowCount(0);
        for (Object[] r : baris) {
            model.addRow(r);
        }
    }

    private LocalDate bacaTanggal(JTextField field) {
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

    private static LocalDate tanggalTenang(JTextField field) {
        String teks = field.getText().trim();
        if (teks.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(teks, TANGGAL);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalDate tanggalDatabase(String teks) {
        if (teks == null || teks.isBlank() || "-".equals(teks)) {
            return null;
        }
        try {
            return LocalDate.parse(teks);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private String jenis() {
        Object nilai = jenis.getSelectedItem();
        return nilai == null ? PERILAKU : nilai.toString();
    }

    private String kodeKelas() {
        Object nilai = kelas.getSelectedItem();
        return nilai == null || "Semua kelas".equals(nilai) ? null : nilai.toString();
    }

    /** Label periode dari isian tanggal; kosong berarti semua periode. */
    private String periodeTeks() {
        LocalDate awal = tanggalTenang(dari);
        LocalDate akhir = tanggalTenang(sampai);
        if (awal != null && akhir != null) {
            return awal.format(TANGGAL_PANJANG) + " s.d. " + akhir.format(TANGGAL_PANJANG);
        }
        if (awal != null) {
            return "sejak " + awal.format(TANGGAL_PANJANG);
        }
        if (akhir != null) {
            return "sampai " + akhir.format(TANGGAL_PANJANG);
        }
        return "semua periode";
    }

    private String kelasTeks() {
        Object nilai = kelas.getSelectedItem();
        return nilai == null ? "Semua kelas" : nilai.toString();
    }

    /**
     * Bangun laporan resmi sesuai jenis yang dipilih. Mengembalikan null bila
     * filter belum valid atau data kosong (pesan sudah ditampilkan).
     */
    private LaporanTabelCetak buatLaporan() {
        muat();
        if (dariTidakValid || sampaiTidakValid) {
            return null;
        }
        if (model.getRowCount() == 0) {
            CrudPageSupport.info(this, "Belum ada data untuk dibuat laporan. Klik Tampilkan dulu.");
            return null;
        }
        switch (jenis()) {
            case BIMBINGAN -> {
                return new LaporanBimbinganCetak(dataBimbingan, periodeTeks(), kelasTeks(),
                        dicetakOleh());
            }
            case SISWA -> {
                return new LaporanSiswaCetak(dataSiswa, kelasTeks(), kataKunci.getText(),
                        dicetakOleh());
            }
            case SOSIOMETRI -> {
                if (kegiatanTerpilih == null) {
                    CrudPageSupport.info(this, "Pilih kegiatan sosiometri terlebih dahulu.");
                    return null;
                }
                return new LaporanSosiometriCetak(kegiatanTerpilih, dataSosiometri,
                        dicetakOleh());
            }
            default -> {
                return new LaporanPerilakuCetak(dataPerilaku, periodeTeks(), kelasTeks(),
                        kategori.getSelectedItem() == null ? "Semua kategori"
                                : kategori.getSelectedItem().toString(), dicetakOleh());
            }
        }
    }

    /**
     * Cetak laporan resmi: kop surat SMP Negeri 147 Jakarta, tabel berpindah
     * halaman, dan tanda tangan Kepala Sekolah.
     */
    private void cetak() {
        LaporanTabelCetak laporan = buatLaporan();
        if (laporan == null) {
            return;
        }
        try {
            java.awt.print.PrinterJob job = java.awt.print.PrinterJob.getPrinterJob();
            job.setJobName("Laporan " + jenis() + " " + IdentitasSekolah.namaPendek());
            java.awt.print.PageFormat halaman = job.defaultPage();
            halaman.setOrientation(java.awt.print.PageFormat.LANDSCAPE);
            job.setPrintable(laporan, halaman);
            if (job.printDialog()) {
                job.print();
            }
        } catch (Exception e) {
            CrudPageSupport.galat(this, new RuntimeException(
                    "Gagal mencetak laporan: " + e.getMessage(), e));
        }
    }

    /** Ekspor laporan resmi yang sedang tampil menjadi berkas PDF. */
    private void eksporPdf() {
        LaporanTabelCetak laporan = buatLaporan();
        if (laporan == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan laporan sebagai PDF");
        chooser.setSelectedFile(new File("laporan-" + slug(jenis()) + "-smpn147.pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas PDF", "pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }
        try {
            laporan.simpanPdf(file);
            CrudPageSupport.info(this, "Laporan PDF disimpan di " + file.getAbsolutePath());
        } catch (IOException e) {
            CrudPageSupport.galat(this, new RuntimeException(
                    "Gagal menyimpan PDF: " + e.getMessage(), e));
        }
    }

    private void ekspor() {
        if (model.getRowCount() == 0) {
            CrudPageSupport.info(this, "Belum ada data untuk diekspor. Klik Tampilkan dulu.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan laporan sebagai CSV");
        chooser.setSelectedFile(new File("laporan-" + slug(jenis()) + "-smpn147.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try (PrintWriter penulis = new PrintWriter(file, StandardCharsets.UTF_8)) {
            List<String> kolom = new ArrayList<>();
            for (int i = 0; i < model.getColumnCount(); i++) {
                kolom.add(aman(model.getColumnName(i)));
            }
            penulis.println(String.join(";", kolom));
            for (int r = 0; r < model.getRowCount(); r++) {
                List<String> isi = new ArrayList<>();
                for (int k = 0; k < model.getColumnCount(); k++) {
                    Object nilai = model.getValueAt(r, k);
                    isi.add(aman(nilai == null ? "" : nilai.toString()));
                }
                penulis.println(String.join(";", isi));
            }
            CrudPageSupport.info(this, "Laporan disimpan di " + file.getAbsolutePath());
        } catch (IOException e) {
            CrudPageSupport.galat(this, new RuntimeException(
                    "Gagal menyimpan berkas: " + e.getMessage(), e));
        }
    }

    private static String slug(String teks) {
        return teks.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    private static String aman(String nilai) {
        return nilai == null ? "" : nilai.replace(';', ',').replace('\n', ' ');
    }

    private static String dicetakOleh() {
        Pengguna pengguna = Session.pengguna();
        if (pengguna == null) {
            return "";
        }
        return pengguna.namaGuru() + " (" + pengguna.labelRole() + ")";
    }

    @Override
    public String title() {
        return "Laporan";
    }

    @Override
    public String subtitle() {
        return "Empat laporan resmi berkop surat: perilaku, bimbingan, siswa, sosiometri.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muatReferensi();
        terapkanJenis();
        muat();
    }
}
