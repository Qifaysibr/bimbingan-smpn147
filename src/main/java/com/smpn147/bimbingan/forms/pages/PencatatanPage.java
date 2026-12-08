package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.dao.CatatanPerilakuDao;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.dao.SiswaDao;
import com.smpn147.bimbingan.model.Models.CatatanPerilaku;
import com.smpn147.bimbingan.model.Models.Kelas;
import com.smpn147.bimbingan.model.Models.Siswa;
import com.smpn147.bimbingan.model.Models.StatusPerilaku;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.PlaceholderTextField;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Halaman Pencatatan Perilaku: input dan pemantauan catatan perilaku siswa. */
public class PencatatanPage extends JPanel implements Page {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JComboBox<Siswa> siswa = FormKit.combo(new ArrayList<Siswa>());
    private final JComboBox<StatusPerilaku> status = FormKit.combo(new ArrayList<StatusPerilaku>());
    private final JTextField tanggal = FormKit.field(TANGGAL.format(LocalDate.now()));
    private final JTextField jenis = FormKit.field();
    private final JTextArea deskripsi = FormKit.area(3);
    private final JTextField tindakLanjut = FormKit.field();

    private final PlaceholderTextField cari = new PlaceholderTextField();
    private final JComboBox<String> filterKelas = FormKit.combo("Semua kelas");
    private final JComboBox<String> filterKategori = FormKit.combo("Semua kategori", "POSITIF",
            "PEMANTAUAN");

    private final DefaultTableModel model = Ui.model(new String[]{"Tanggal", "Siswa", "Kelas",
        "Status", "Jenis perilaku", "Deskripsi", "Tindak lanjut", "Guru"});
    private final JTable tabel = Ui.table(model, 32);

    private final List<CatatanPerilaku> data = new ArrayList<>();
    private long idTerpilih;

    public PencatatanPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
    }

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("Siswa", siswa);
        grid.add("Status perilaku", status);
        grid.add("Tanggal kejadian", tanggal);
        grid.add("Jenis perilaku", jenis);
        grid.add("Deskripsi", FormKit.areaScroll(deskripsi, 66));
        grid.add("Tindak lanjut", tindakLanjut);

        AppButton simpan = FormKit.primary("Simpan", Icons.Type.SAVE);
        simpan.addActionListener(e -> simpan());
        AppButton ubah = FormKit.secondary("Ubah", Icons.Type.EDIT);
        ubah.addActionListener(e -> ubah());
        AppButton hapus = FormKit.danger("Hapus", Icons.Type.TRASH);
        hapus.addActionListener(e -> hapus());
        AppButton baru = FormKit.soft("Baru", Icons.Type.PLUS);
        baru.addActionListener(e -> reset());

        isi.add(grid, BorderLayout.CENTER);
        JPanel aksi = Ui.panel(null);
        aksi.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 8));
        aksi.add(simpan);
        aksi.add(ubah);
        aksi.add(hapus);
        aksi.add(baru);
        isi.add(aksi, BorderLayout.SOUTH);

        tanggal.setToolTipText("Format dd/MM/yyyy");
        return CrudPageSupport.kartuForm("Form Catatan Perilaku", "Catat perilaku siswa", isi);
    }

    private JComponent bangunDaftar() {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });

        JPanel filter = Ui.panel(new BorderLayout());
        JPanel kiri = Ui.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cari.setPreferredSize(new java.awt.Dimension(200, 32));
        cari.setPlaceholder("Cari nama atau NIS");
        filterKelas.setPreferredSize(new java.awt.Dimension(140, 32));
        filterKategori.setPreferredSize(new java.awt.Dimension(150, 32));
        AppButton tampilkan = FormKit.secondary("Tampilkan", Icons.Type.SEARCH);
        tampilkan.addActionListener(e -> muat());
        AppButton reset = FormKit.soft("Reset", Icons.Type.REFRESH);
        reset.addActionListener(e -> {
            cari.setText("");
            filterKelas.setSelectedIndex(0);
            filterKategori.setSelectedIndex(0);
            muat();
        });
        kiri.add(cari);
        kiri.add(filterKelas);
        kiri.add(filterKategori);
        kiri.add(tampilkan);
        kiri.add(reset);
        filter.add(kiri, BorderLayout.WEST);

        return CrudPageSupport.kartuDaftar("Daftar Catatan Perilaku",
                "Filter berdasarkan kelas dan kategori", filter, tabel);
    }

    private void muatReferensi() {
        try {
            CrudPageSupport.isiCombo(siswa, SiswaDao.cari(""));
            CrudPageSupport.isiCombo(status, ReferensiDao.statusPerilaku());
            List<String> kodeKelas = new ArrayList<>();
            kodeKelas.add("Semua kelas");
            for (Kelas k : ReferensiDao.kelas()) {
                if (!kodeKelas.contains(k.kode())) {
                    kodeKelas.add(k.kode());
                }
            }
            Object dipilih = filterKelas.getSelectedItem();
            filterKelas.removeAllItems();
            for (String k : kodeKelas) {
                filterKelas.addItem(k);
            }
            if (dipilih != null) {
                CrudPageSupport.pilihCombo(filterKelas, dipilih);
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muat() {
        try {
            String kelas = filterKelas.getSelectedItem() == null
                    || "Semua kelas".equals(filterKelas.getSelectedItem())
                            ? null : (String) filterKelas.getSelectedItem();
            String kategori = filterKategori.getSelectedItem() == null
                    || "Semua kategori".equals(filterKategori.getSelectedItem())
                            ? null : (String) filterKategori.getSelectedItem();
            data.clear();
            data.addAll(CatatanPerilakuDao.cari(cari.getText(), kelas, kategori, null, null));
            model.setRowCount(0);
            for (CatatanPerilaku c : data) {
                model.addRow(new Object[]{c.tanggal(), c.siswa(), c.kelas(), c.status(),
                    c.jenis(), c.deskripsi(), c.tindakLanjut(), c.guru()});
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void isiFormDariTabel() {
        int baris = tabel.getSelectedRow();
        if (baris < 0 || baris >= data.size()) {
            return;
        }
        CatatanPerilaku c = data.get(baris);
        idTerpilih = c.id();
        pilihSiswa(c.nis());
        CrudPageSupport.pilihCombo(status, c.status());
        tanggal.setText(formatTanggal(c.tanggal()));
        jenis.setText(c.jenis());
        deskripsi.setText(c.deskripsi());
        tindakLanjut.setText("-".equals(c.tindakLanjut()) ? "" : c.tindakLanjut());
    }

    private void pilihSiswa(String nis) {
        for (int i = 0; i < siswa.getItemCount(); i++) {
            if (siswa.getItemAt(i).nis().equals(nis)) {
                siswa.setSelectedIndex(i);
                return;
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
            Siswa s = (Siswa) siswa.getSelectedItem();
            StatusPerilaku st = (StatusPerilaku) status.getSelectedItem();
            long idGuru = Session.pengguna() == null ? 0 : Session.pengguna().idGuru();
            CatatanPerilakuDao.simpan(s.id(), idGuru, st.id(), tgl, jenis.getText(),
                    deskripsi.getText(), tindakLanjut.getText());
            reset();
            muat();
            CrudPageSupport.info(this, "Catatan perilaku berhasil disimpan.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubah() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih catatan perilaku pada tabel terlebih dahulu.");
            return;
        }
        LocalDate tgl = bacaTanggal();
        if (tgl == null || !validasi()) {
            return;
        }
        try {
            Siswa s = (Siswa) siswa.getSelectedItem();
            StatusPerilaku st = (StatusPerilaku) status.getSelectedItem();
            long idGuru = Session.pengguna() == null ? 0 : Session.pengguna().idGuru();
            CatatanPerilakuDao.ubah(idTerpilih, s.id(), idGuru, st.id(), tgl, jenis.getText(),
                    deskripsi.getText(), tindakLanjut.getText());
            reset();
            muat();
            CrudPageSupport.info(this, "Catatan perilaku berhasil diubah.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void hapus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih catatan perilaku pada tabel terlebih dahulu.");
            return;
        }
        if (!CrudPageSupport.konfirmasi(this, "Hapus catatan perilaku terpilih?")) {
            return;
        }
        try {
            CatatanPerilakuDao.hapus(idTerpilih);
            reset();
            muat();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private LocalDate bacaTanggal() {
        try {
            return LocalDate.parse(tanggal.getText().trim(), TANGGAL);
        } catch (DateTimeParseException e) {
            CrudPageSupport.info(this, "Format tanggal harus dd/MM/yyyy, contoh 12/11/2026.");
            tanggal.requestFocus();
            return null;
        }
    }

    private boolean validasi() {
        if (siswa.getSelectedItem() == null) {
            CrudPageSupport.info(this, "Pilih siswa terlebih dahulu.");
            return false;
        }
        if (status.getSelectedItem() == null) {
            CrudPageSupport.info(this, "Pilih status perilaku terlebih dahulu.");
            return false;
        }
        if (jenis.getText().trim().isEmpty() || deskripsi.getText().trim().isEmpty()) {
            CrudPageSupport.info(this, "Jenis perilaku dan deskripsi wajib diisi.");
            jenis.requestFocus();
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        if (siswa.getItemCount() > 0) {
            siswa.setSelectedIndex(0);
        }
        if (status.getItemCount() > 0) {
            status.setSelectedIndex(0);
        }
        tanggal.setText(TANGGAL.format(LocalDate.now()));
        jenis.setText("");
        deskripsi.setText("");
        tindakLanjut.setText("");
        tabel.clearSelection();
        jenis.requestFocus();
    }

    @Override
    public String title() {
        return "Pencatatan Perilaku";
    }

    @Override
    public String subtitle() {
        return "Catat perilaku baik, perlu perhatian, dan pembinaan siswa.";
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
