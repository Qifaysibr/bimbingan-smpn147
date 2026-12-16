package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import com.smpn147.bimbingan.model.Models.KelasAjaran;
import com.smpn147.bimbingan.model.Models.PertanyaanSosiometri;
import com.smpn147.bimbingan.model.Models.RekapSosiometri;
import com.smpn147.bimbingan.model.Models.TahunAjaran;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Halaman Sosiometri: kegiatan dengan daftar pertanyaan (berapa pun banyaknya),
 * masing-masing berjenis "disukai" atau "tidak disukai", status kegiatan, dan
 * rekap hasil per siswa (gabungan atau per pertanyaan).
 */
public class SosiometriPage extends JPanel implements Page {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String SEMUA = "Semua pertanyaan (gabungan)";

    private final JTextField nama = FormKit.field();
    private final JComboBox<KelasAjaran> kelas = FormKit.combo(new ArrayList<KelasAjaran>());
    private final JTextField tanggal = FormKit.field(TANGGAL.format(LocalDate.now()));
    private final JComboBox<String> status = FormKit.combo("DRAFT", "BERLANGSUNG", "SELESAI");

    /** Daftar pertanyaan yang sedang disunting (id 0 = belum tersimpan). */
    private final List<PertanyaanSosiometri> soal = new ArrayList<>();
    /** Pertanyaan kegiatan sebagaimana tersimpan di database saat dimuat. */
    private final List<PertanyaanSosiometri> soalTersimpan = new ArrayList<>();
    private final DefaultTableModel modelSoal = Ui.model(
            new String[]{"#", "Kriteria", "Jenis", "Maks"});
    private final JTable tabelSoal = Ui.table(modelSoal, 26);

    private final DefaultTableModel modelKegiatan = Ui.model(
            new String[]{"Kegiatan", "Kelas", "Tanggal", "Status", "Pertanyaan"});
    private final JTable tabelKegiatan = Ui.table(modelKegiatan, 32);

    private final JComboBox<Object> filterRekap = new JComboBox<>();
    private final DefaultTableModel modelHasil = Ui.model(
            new String[]{"Siswa", "NIS", "Disukai", "Tidak disukai", "Keterangan"});
    private final JTable tabelHasil = Ui.table(modelHasil, 30);

    private final List<KegiatanSosiometri> data = new ArrayList<>();
    private long idTerpilih;
    private boolean memuatFilter;

    public SosiometriPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
        soalBawaan();
    }

    // ---------------------------------------------------------------- tampilan

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("Nama kegiatan", nama);
        grid.add("Kelas", kelas);
        grid.add("Tanggal kegiatan", tanggal);
        grid.add("Status", status);
        grid.add("Daftar pertanyaan (urut sesuai tampilan di web)", bangunEditorSoal());

        JScrollPane gulir = new JScrollPane(grid);
        gulir.setBorder(null);
        gulir.setOpaque(false);
        gulir.getViewport().setOpaque(false);
        gulir.getVerticalScrollBar().setUnitIncrement(16);
        gulir.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        isi.add(gulir, BorderLayout.CENTER);

        AppButton simpan = FormKit.primary("Simpan", Icons.Type.SAVE);
        simpan.setToolTipText("Kegiatan baru dibuat bila tidak ada yang dipilih; "
                + "bila ada, kegiatan terpilih diperbarui");
        simpan.addActionListener(e -> simpan());
        AppButton perbarui = FormKit.secondary("Ubah status", Icons.Type.REFRESH);
        perbarui.addActionListener(e -> ubahStatus());
        AppButton hapus = FormKit.danger("Hapus", Icons.Type.TRASH);
        hapus.addActionListener(e -> hapus());
        AppButton baru = FormKit.soft("Baru", Icons.Type.PLUS);
        baru.addActionListener(e -> reset());
        AppButton kodeWeb = FormKit.secondary("Kode vote web", Icons.Type.SHARE);
        kodeWeb.setToolTipText("Buat & cetak kode agar siswa mengisi angket sendiri lewat web");
        kodeWeb.addActionListener(e -> bukaKodeVote());

        JPanel aksi = Ui.panel(new FlowLayout(FlowLayout.LEFT, 6, 8));
        aksi.add(simpan);
        aksi.add(perbarui);
        aksi.add(hapus);
        aksi.add(baru);
        JPanel aksiWeb = Ui.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        aksiWeb.add(kodeWeb);
        JPanel semuaAksi = Ui.panel(new BorderLayout());
        semuaAksi.add(aksi, BorderLayout.CENTER);
        semuaAksi.add(aksiWeb, BorderLayout.SOUTH);
        isi.add(semuaAksi, BorderLayout.SOUTH);
        return CrudPageSupport.kartuForm("Form Kegiatan Sosiometri",
                "Pertanyaan disukai & tidak disukai, alasan wajib di web", isi);
    }

    private JComponent bangunEditorSoal() {
        tabelSoal.getColumnModel().getColumn(0).setMaxWidth(28);
        tabelSoal.getColumnModel().getColumn(2).setPreferredWidth(70);
        tabelSoal.getColumnModel().getColumn(3).setMinWidth(48);
        tabelSoal.getColumnModel().getColumn(3).setMaxWidth(56);
        tabelSoal.setToolTipText("Klik dua kali untuk mengubah pertanyaan");
        tabelSoal.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ubahSoal();
                }
            }
        });
        JScrollPane gulir = Ui.scroll(tabelSoal);
        gulir.setPreferredSize(new Dimension(200, Theme.scaled(150)));
        gulir.getViewport().setBackground(java.awt.Color.WHITE);

        AppButton tambah = FormKit.soft("Tambah", Icons.Type.PLUS);
        tambah.addActionListener(e -> tambahSoal());
        AppButton ubah = FormKit.soft("Ubah", Icons.Type.EDIT);
        ubah.addActionListener(e -> ubahSoal());
        AppButton hapusSoal = FormKit.soft("Hapus", Icons.Type.TRASH);
        hapusSoal.addActionListener(e -> hapusSoal());
        AppButton naik = FormKit.soft("Naik", null);
        naik.addActionListener(e -> geserSoal(-1));
        AppButton turun = FormKit.soft("Turun", Icons.Type.CHEVRON_DOWN);
        turun.addActionListener(e -> geserSoal(1));

        JPanel tombol = Ui.panel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        tombol.add(tambah);
        tombol.add(ubah);
        tombol.add(hapusSoal);
        tombol.add(naik);
        tombol.add(turun);

        JPanel panel = Ui.panel(new BorderLayout(0, 2));
        panel.add(gulir, BorderLayout.CENTER);
        panel.add(tombol, BorderLayout.SOUTH);
        return panel;
    }

    private JComponent bangunDaftar() {
        tabelKegiatan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
                isiFilterRekap();
                muatHasil();
            }
        });

        JPanel kiri = Ui.panel(new BorderLayout(0, 10));
        kiri.add(CrudPageSupport.kartuDaftar("Daftar Kegiatan",
                "Klik baris untuk menyunting dan melihat rekap", null, tabelKegiatan),
                BorderLayout.CENTER);

        filterRekap.addActionListener(e -> {
            if (!memuatFilter) {
                muatHasil();
            }
        });
        filterRekap.setPreferredSize(new Dimension(280, Theme.scaled(30)));
        JPanel barisFilter = Ui.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        barisFilter.add(Ui.label("Tampilkan", 10, Font.BOLD, Theme.SLATE_600));
        barisFilter.add(filterRekap);
        JPanel isiRekap = Ui.panel(new BorderLayout(0, 8));
        isiRekap.add(barisFilter, BorderLayout.NORTH);
        isiRekap.add(Ui.roundedTable(tabelHasil), BorderLayout.CENTER);

        JPanel kanan = FormKit.card("Rekap Hasil Kegiatan", Icons.Type.NETWORK,
                "Berapa kali tiap siswa disukai / tidak disukai teman sekelas", isiRekap);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, kiri, kanan);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setOpaque(false);
        split.setDividerSize(10);
        return split;
    }

    // ------------------------------------------------------------ pertanyaan

    private void soalBawaan() {
        soal.clear();
        soalTersimpan.clear();
        soal.add(new PertanyaanSosiometri(0, "Disukai",
                "Siapa teman di kelasmu yang paling kamu sukai?", 3, "POSITIF"));
        soal.add(new PertanyaanSosiometri(0, "Tidak disukai",
                "Siapa teman di kelasmu yang paling tidak kamu sukai?", 3, "NEGATIF"));
        soal.add(new PertanyaanSosiometri(0, "Teman belajar",
                "Siapa teman yang paling sering kamu ajak belajar bersama?", 3, "POSITIF"));
        tampilkanSoal();
    }

    private void tampilkanSoal() {
        int terpilih = tabelSoal.getSelectedRow();
        modelSoal.setRowCount(0);
        for (int i = 0; i < soal.size(); i++) {
            PertanyaanSosiometri q = soal.get(i);
            modelSoal.addRow(new Object[]{i + 1, q.kriteria(), q.labelJenis(), q.maksimal()});
        }
        if (terpilih >= 0 && terpilih < soal.size()) {
            tabelSoal.setRowSelectionInterval(terpilih, terpilih);
        }
    }

    private void tambahSoal() {
        PertanyaanSosiometri baru = dialogSoal(null, -1);
        if (baru != null) {
            soal.add(baru);
            tampilkanSoal();
            tabelSoal.setRowSelectionInterval(soal.size() - 1, soal.size() - 1);
        }
    }

    private void ubahSoal() {
        int i = tabelSoal.getSelectedRow();
        if (i < 0) {
            CrudPageSupport.info(this, "Pilih pertanyaan pada daftar terlebih dahulu.");
            return;
        }
        PertanyaanSosiometri hasil = dialogSoal(soal.get(i), i);
        if (hasil != null) {
            soal.set(i, hasil);
            tampilkanSoal();
        }
    }

    private void hapusSoal() {
        int i = tabelSoal.getSelectedRow();
        if (i < 0) {
            CrudPageSupport.info(this, "Pilih pertanyaan pada daftar terlebih dahulu.");
            return;
        }
        if (soal.size() == 1) {
            CrudPageSupport.info(this, "Kegiatan minimal punya satu pertanyaan.");
            return;
        }
        soal.remove(i);
        tampilkanSoal();
    }

    private void geserSoal(int arah) {
        int i = tabelSoal.getSelectedRow();
        int j = i + arah;
        if (i < 0 || j < 0 || j >= soal.size()) {
            return;
        }
        PertanyaanSosiometri a = soal.get(i);
        soal.set(i, soal.get(j));
        soal.set(j, a);
        tampilkanSoal();
        tabelSoal.setRowSelectionInterval(j, j);
    }

    /** Dialog tambah/ubah pertanyaan. {@code posisi} = indeks yang diubah, -1 bila baru. */
    private PertanyaanSosiometri dialogSoal(PertanyaanSosiometri awal, int posisi) {
        JComboBox<String> jenis = FormKit.combo("Disukai", "Tidak disukai");
        JTextField kriteria = FormKit.field(awal == null ? "" : awal.kriteria());
        JTextArea teks = FormKit.area(3);
        teks.setText(awal == null ? "" : awal.pertanyaan());
        JSpinner maks = new JSpinner(new SpinnerNumberModel(
                awal == null ? 3 : Math.max(1, Math.min(10, awal.maksimal())), 1, 10, 1));
        if (awal != null && awal.negatif()) {
            jenis.setSelectedIndex(1);
        }
        boolean punyaJawaban = awal != null && awal.id() != 0
                && SosiometriDao.jumlahJawabanPertanyaan(awal.id()) > 0;
        if (punyaJawaban) {
            jenis.setEnabled(false);
            jenis.setToolTipText("Jenis tidak bisa diubah karena pertanyaan ini sudah dijawab siswa");
        }

        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("Jenis pilihan", jenis);
        grid.add("Kriteria (judul singkat, mis. Teman belajar)", kriteria);
        grid.add("Pertanyaan untuk siswa", FormKit.areaScroll(teks, 64));
        grid.add("Maksimal teman yang boleh dipilih", maks);
        if (punyaJawaban) {
            JLabel catatan = Ui.label("Sudah ada jawaban: jenis pilihan dikunci.", 9.5,
                    Font.PLAIN, Theme.WARNING_DARK);
            grid.addFull(catatan);
        }
        grid.setPreferredSize(new Dimension(Theme.scaled(380), grid.getPreferredSize().height));

        while (true) {
            int ok = JOptionPane.showConfirmDialog(this, grid,
                    awal == null ? "Tambah pertanyaan" : "Ubah pertanyaan",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) {
                return null;
            }
            String k = kriteria.getText().trim();
            String t = teks.getText().trim();
            if (k.isEmpty() || t.isEmpty()) {
                CrudPageSupport.info(this, "Kriteria dan pertanyaan wajib diisi.");
                continue;
            }
            if (k.length() > 100) {
                CrudPageSupport.info(this, "Kriteria maksimal 100 karakter.");
                continue;
            }
            boolean kembar = false;
            for (int i = 0; i < soal.size(); i++) {
                if (i != posisi && soal.get(i).kriteria().equalsIgnoreCase(k)) {
                    kembar = true;
                }
            }
            if (kembar) {
                CrudPageSupport.info(this, "Kriteria \"" + k + "\" sudah dipakai pertanyaan lain. "
                        + "Gunakan judul yang berbeda.");
                continue;
            }
            return new PertanyaanSosiometri(awal == null ? 0 : awal.id(), k, t,
                    (Integer) maks.getValue(), jenis.getSelectedIndex() == 1 ? "NEGATIF" : "POSITIF");
        }
    }

    // ------------------------------------------------------------------- data

    private void muatKelas() {
        try {
            TahunAjaran aktif = ReferensiDao.tahunAjaranAktif();
            if (aktif != null) {
                CrudPageSupport.isiCombo(kelas, ReferensiDao.kelasAjaran(aktif.id()));
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muat() {
        try {
            data.clear();
            data.addAll(SosiometriDao.semua());
            modelKegiatan.setRowCount(0);
            int pilihUlang = -1;
            for (int i = 0; i < data.size(); i++) {
                KegiatanSosiometri k = data.get(i);
                modelKegiatan.addRow(new Object[]{k.nama(), k.kelas(), k.tanggal(), k.status(),
                    k.pertanyaan()});
                if (k.id() == idTerpilih) {
                    pilihUlang = i;
                }
            }
            if (pilihUlang >= 0) {
                tabelKegiatan.setRowSelectionInterval(pilihUlang, pilihUlang);
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void isiFilterRekap() {
        memuatFilter = true;
        try {
            filterRekap.removeAllItems();
            filterRekap.addItem(SEMUA);
            if (idTerpilih != 0) {
                for (PertanyaanSosiometri q : soalTersimpan) {
                    filterRekap.addItem(q);
                }
            }
        } finally {
            memuatFilter = false;
        }
    }

    private void muatHasil() {
        modelHasil.setRowCount(0);
        if (idTerpilih == 0) {
            return;
        }
        Object f = filterRekap.getSelectedItem();
        long idPertanyaan = f instanceof PertanyaanSosiometri q ? q.id() : 0;
        try {
            List<RekapSosiometri> rekap = SosiometriDao.rekap(idTerpilih, idPertanyaan);
            long maksSuka = rekap.stream().mapToLong(RekapSosiometri::disukai).max().orElse(0);
            long maksTidak = rekap.stream().mapToLong(RekapSosiometri::tidakDisukai).max().orElse(0);
            for (RekapSosiometri r : rekap) {
                modelHasil.addRow(new Object[]{r.nama(), r.nis(), r.disukai() + " kali",
                    r.tidakDisukai() + " kali", r.keterangan(maksSuka, maksTidak)});
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void isiFormDariTabel() {
        int baris = tabelKegiatan.getSelectedRow();
        if (baris < 0 || baris >= data.size()) {
            return;
        }
        KegiatanSosiometri k = data.get(baris);
        idTerpilih = k.id();
        nama.setText(k.nama());
        CrudPageSupport.pilihCombo(status, k.status());
        tanggal.setText(formatTanggal(k.tanggal()));
        for (int i = 0; i < kelas.getItemCount(); i++) {
            if (kelas.getItemAt(i).kodeKelas().equals(k.kelas())) {
                kelas.setSelectedIndex(i);
                break;
            }
        }
        try {
            soalTersimpan.clear();
            soalTersimpan.addAll(SosiometriDao.pertanyaanSemua(k.id()));
            soal.clear();
            soal.addAll(soalTersimpan);
            tampilkanSoal();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private String formatTanggal(String iso) {
        try {
            return TANGGAL.format(LocalDate.parse(iso));
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    // ------------------------------------------------------------------- aksi

    private void simpan() {
        LocalDate tgl = bacaTanggal();
        if (tgl == null || !validasi()) {
            return;
        }
        KelasAjaran k = (KelasAjaran) kelas.getSelectedItem();
        try {
            if (idTerpilih == 0) {
                long idGuru = Session.pengguna() == null ? 0 : Session.pengguna().idGuru();
                idTerpilih = SosiometriDao.simpan(nama.getText(), k.id(), idGuru, tgl,
                        (String) status.getSelectedItem(), soal);
                CrudPageSupport.info(this, "Kegiatan sosiometri baru disimpan dengan "
                        + soal.size() + " pertanyaan.");
            } else {
                List<String> terhapus = new ArrayList<>();
                for (PertanyaanSosiometri lama : soalTersimpan) {
                    if (soal.stream().noneMatch(q -> q.id() == lama.id())
                            && SosiometriDao.jumlahJawabanPertanyaan(lama.id()) > 0) {
                        terhapus.add(lama.kriteria());
                    }
                }
                if (!terhapus.isEmpty() && !CrudPageSupport.konfirmasi(this,
                        "Pertanyaan " + String.join(", ", terhapus) + " sudah dijawab siswa.\n"
                        + "Menghapusnya juga menghapus semua jawabannya. Lanjutkan?")) {
                    return;
                }
                SosiometriDao.perbarui(idTerpilih, nama.getText(), k.id(), tgl,
                        (String) status.getSelectedItem(), soal);
                CrudPageSupport.info(this, "Kegiatan dan " + soal.size()
                        + " pertanyaannya diperbarui.");
            }
            muat();
            isiFormDariTabel();
            isiFilterRekap();
            muatHasil();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubahStatus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih kegiatan sosiometri pada tabel terlebih dahulu.");
            return;
        }
        try {
            SosiometriDao.ubahStatus(idTerpilih, (String) status.getSelectedItem());
            muat();
            CrudPageSupport.info(this, "Status kegiatan diperbarui menjadi "
                    + status.getSelectedItem() + ".");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    /** Kode vote web: siswa mengisi angket sendiri lewat HP. */
    private void bukaKodeVote() {
        KegiatanSosiometri kegiatan = null;
        for (KegiatanSosiometri k : data) {
            if (k.id() == idTerpilih) {
                kegiatan = k;
            }
        }
        if (kegiatan == null) {
            CrudPageSupport.info(this, "Pilih kegiatan sosiometri pada tabel terlebih dahulu.");
            return;
        }
        new KodeVoteDialog(javax.swing.SwingUtilities.getWindowAncestor(this), kegiatan)
                .setVisible(true);
        muat();
        muatHasil();
    }

    private void hapus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih kegiatan sosiometri pada tabel terlebih dahulu.");
            return;
        }
        if (!CrudPageSupport.konfirmasi(this,
                "Hapus kegiatan beserta pertanyaan dan jawabannya?")) {
            return;
        }
        try {
            SosiometriDao.hapus(idTerpilih);
            reset();
            muat();
            modelHasil.setRowCount(0);
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private LocalDate bacaTanggal() {
        try {
            return LocalDate.parse(tanggal.getText().trim(), TANGGAL);
        } catch (DateTimeParseException e) {
            CrudPageSupport.info(this, "Format tanggal harus dd/MM/yyyy.");
            tanggal.requestFocus();
            return null;
        }
    }

    private boolean validasi() {
        if (nama.getText().trim().isEmpty()) {
            CrudPageSupport.info(this, "Nama kegiatan wajib diisi.");
            nama.requestFocus();
            return false;
        }
        if (kelas.getSelectedItem() == null) {
            CrudPageSupport.info(this, "Belum ada kelas pada tahun ajaran aktif.");
            return false;
        }
        if (soal.isEmpty()) {
            CrudPageSupport.info(this, "Tambahkan minimal satu pertanyaan.");
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        nama.setText("");
        tanggal.setText(TANGGAL.format(LocalDate.now()));
        status.setSelectedIndex(0);
        soalBawaan();
        tabelKegiatan.clearSelection();
        isiFilterRekap();
        modelHasil.setRowCount(0);
        nama.requestFocus();
    }

    // -------------------------------------------------------------------- Page

    @Override
    public String title() {
        return "Sosiometri";
    }

    @Override
    public String subtitle() {
        return "Kelola kegiatan sosiometri, daftar pertanyaannya, dan rekap pilihan siswa.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muatKelas();
        muat();
        isiFilterRekap();
    }
}
