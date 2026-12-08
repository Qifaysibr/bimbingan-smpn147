package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.model.Models.HasilSosiometri;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import com.smpn147.bimbingan.model.Models.KelasAjaran;
import com.smpn147.bimbingan.model.Models.TahunAjaran;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/** Halaman Sosiometri: kegiatan, pertanyaan, status, dan rekap hasil pilihan. */
public class SosiometriPage extends JPanel implements Page {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JTextField nama = FormKit.field();
    private final JComboBox<KelasAjaran> kelas = FormKit.combo(new ArrayList<KelasAjaran>());
    private final JTextField tanggal = FormKit.field(TANGGAL.format(LocalDate.now()));
    private final JComboBox<String> status = FormKit.combo("DRAFT", "BERLANGSUNG", "SELESAI");
    private final JTextField kriteria = FormKit.field("Teman belajar");
    private final JTextArea pertanyaan = FormKit.area(3);
    private final JSpinner maksimal = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));

    private final DefaultTableModel modelKegiatan = Ui.model(
            new String[]{"Kegiatan", "Kelas", "Tanggal", "Status", "Pertanyaan"});
    private final JTable tabelKegiatan = Ui.table(modelKegiatan, 32);

    private final DefaultTableModel modelHasil = Ui.model(
            new String[]{"Siswa", "NIS", "Dipilih sebanyak"});
    private final JTable tabelHasil = Ui.table(modelHasil, 30);

    private final List<KegiatanSosiometri> data = new ArrayList<>();
    private long idTerpilih;

    public SosiometriPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
        pertanyaan.setText("Siapa teman yang paling sering kamu ajak belajar bersama?");
    }

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("Nama kegiatan", nama);
        grid.add("Kelas", kelas);
        grid.add("Tanggal kegiatan", tanggal);
        grid.add("Status", status);
        grid.add("Kriteria", kriteria);
        grid.add("Pertanyaan", FormKit.areaScroll(pertanyaan, 62));
        grid.add("Maksimal pilihan", maksimal);

        AppButton simpan = FormKit.primary("Simpan", Icons.Type.SAVE);
        simpan.addActionListener(e -> simpan());
        AppButton perbarui = FormKit.secondary("Ubah status", Icons.Type.REFRESH);
        perbarui.addActionListener(e -> ubahStatus());
        AppButton hapus = FormKit.danger("Hapus", Icons.Type.TRASH);
        hapus.addActionListener(e -> hapus());
        AppButton baru = FormKit.soft("Baru", Icons.Type.PLUS);
        baru.addActionListener(e -> reset());

        isi.add(grid, BorderLayout.CENTER);
        JPanel aksi = Ui.panel(null);
        aksi.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 8));
        aksi.add(simpan);
        aksi.add(perbarui);
        aksi.add(hapus);
        aksi.add(baru);
        isi.add(aksi, BorderLayout.SOUTH);
        return CrudPageSupport.kartuForm("Form Kegiatan Sosiometri",
                "Satu pertanyaan per kegiatan", isi);
    }

    private JComponent bangunDaftar() {
        tabelKegiatan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
                muatHasil();
            }
        });

        JPanel kiri = Ui.panel(new BorderLayout(0, 10));
        kiri.add(CrudPageSupport.kartuDaftar("Daftar Kegiatan",
                "Klik baris untuk melihat rekap hasil", null, tabelKegiatan), BorderLayout.CENTER);

        JPanel kanan = FormKit.card("Rekap Hasil Kegiatan",
                Icons.Type.NETWORK, "Jumlah dipilih teman", tabelHasil);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, kiri, kanan);
        split.setResizeWeight(0.62);
        split.setBorder(null);
        split.setOpaque(false);
        split.setDividerSize(10);
        return split;
    }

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
            for (KegiatanSosiometri k : data) {
                modelKegiatan.addRow(new Object[]{k.nama(), k.kelas(), k.tanggal(), k.status(),
                    k.pertanyaan()});
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muatHasil() {
        modelHasil.setRowCount(0);
        if (idTerpilih == 0) {
            return;
        }
        try {
            List<HasilSosiometri> hasil = SosiometriDao.hasil(idTerpilih);
            for (HasilSosiometri h : hasil) {
                modelHasil.addRow(new Object[]{h.nama(), h.nis(), h.jumlahDipilih() + " kali"});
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
        kriteria.setText("-".equals(k.kriteria()) ? "" : k.kriteria());
        pertanyaan.setText("-".equals(k.pertanyaan()) ? "" : k.pertanyaan());
        if (k.maksimalPilihan() > 0) {
            maksimal.setValue(k.maksimalPilihan());
        }
        for (int i = 0; i < kelas.getItemCount(); i++) {
            if (kelas.getItemAt(i).kodeKelas().equals(k.kelas())) {
                kelas.setSelectedIndex(i);
                break;
            }
        }
    }

    private String formatTanggal(String iso) {
        try {
            return TANGGAL.format(LocalDate.parse(iso));
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    private void simpan() {
        LocalDate tgl = bacaTanggal();
        if (tgl == null || !validasi()) {
            return;
        }
        try {
            KelasAjaran k = (KelasAjaran) kelas.getSelectedItem();
            long idGuru = Session.pengguna() == null ? 0 : Session.pengguna().idGuru();
            long id = SosiometriDao.simpan(nama.getText(), k.id(), idGuru, tgl,
                    (String) status.getSelectedItem(), kriteria.getText(), pertanyaan.getText(),
                    (Integer) maksimal.getValue());
            idTerpilih = id;
            muat();
            muatHasil();
            CrudPageSupport.info(this, "Kegiatan sosiometri berhasil disimpan.");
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
        if (pertanyaan.getText().trim().isEmpty()) {
            CrudPageSupport.info(this, "Pertanyaan sosiometri wajib diisi.");
            pertanyaan.requestFocus();
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        nama.setText("");
        tanggal.setText(TANGGAL.format(LocalDate.now()));
        status.setSelectedIndex(0);
        kriteria.setText("Teman belajar");
        pertanyaan.setText("Siapa teman yang paling sering kamu ajak belajar bersama?");
        maksimal.setValue(3);
        tabelKegiatan.clearSelection();
        nama.requestFocus();
    }

    @Override
    public String title() {
        return "Sosiometri";
    }

    @Override
    public String subtitle() {
        return "Kelola kegiatan sosiometri dan pantau rekap pilihan siswa.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muatKelas();
        muat();
    }
}
