package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.dao.BimbinganDao;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.dao.SiswaDao;
import com.smpn147.bimbingan.model.Models.Bimbingan;
import com.smpn147.bimbingan.model.Models.JenisBimbingan;
import com.smpn147.bimbingan.model.Models.Siswa;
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

/** Halaman Bimbingan Siswa: sesi konseling rahasia (Admin dan Guru BK). */
public class BimbinganPage extends JPanel implements Page {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JTextField nomor = FormKit.field();
    private final JComboBox<Siswa> siswa = FormKit.combo(new ArrayList<Siswa>());
    private final JComboBox<JenisBimbingan> jenis = FormKit.combo(new ArrayList<JenisBimbingan>());
    private final JTextField tanggal = FormKit.field(TANGGAL.format(LocalDate.now()));
    private final JTextField tujuan = FormKit.field();
    private final JTextArea catatan = FormKit.area(3);
    private final JTextArea hasil = FormKit.area(2);
    private final JTextField tindakLanjut = FormKit.field();

    private final PlaceholderTextField cari = new PlaceholderTextField();
    private final DefaultTableModel model = Ui.model(new String[]{"No", "Tanggal", "Siswa",
        "Kelas", "Jenis", "Tujuan", "Hasil", "Guru"});
    private final JTable tabel = Ui.table(model, 32);

    private final List<Bimbingan> data = new ArrayList<>();
    private long idTerpilih;

    public BimbinganPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
    }

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("No. bimbingan", nomor);
        grid.add("Siswa", siswa);
        grid.add("Jenis bimbingan", jenis);
        grid.add("Tanggal", tanggal);
        grid.add("Tujuan", tujuan);
        grid.add("Catatan", FormKit.areaScroll(catatan, 62));
        grid.add("Hasil", FormKit.areaScroll(hasil, 46));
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
        return CrudPageSupport.kartuForm("Form Bimbingan", "Catatan bersifat rahasia", isi);
    }

    private JComponent bangunDaftar() {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });
        return CrudPageSupport.kartuDaftar("Daftar Bimbingan",
                "Hanya Admin dan Guru BK",
                CrudPageSupport.pencarian(cari, "Cari nama siswa atau no. bimbingan", this::muat, () -> {
                    cari.setText("");
                    muat();
                }), tabel);
    }

    private void muatReferensi() {
        try {
            CrudPageSupport.isiCombo(siswa, SiswaDao.cari(""));
            CrudPageSupport.isiCombo(jenis, ReferensiDao.jenisBimbingan());
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muat() {
        try {
            data.clear();
            data.addAll(BimbinganDao.cari(cari.getText(), null));
            model.setRowCount(0);
            for (Bimbingan b : data) {
                model.addRow(new Object[]{b.no(), b.tanggal(), b.siswa(), b.kelas(), b.jenis(),
                    b.tujuan(), b.hasil(), b.guru()});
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
        Bimbingan b = data.get(baris);
        idTerpilih = b.id();
        nomor.setText(b.no());
        pilihSiswa(b.nis());
        CrudPageSupport.pilihCombo(jenis, b.jenis());
        tanggal.setText(formatTanggal(b.tanggal()));
        tujuan.setText("-".equals(b.tujuan()) ? "" : b.tujuan());
        catatan.setText("-".equals(b.catatan()) ? "" : b.catatan());
        hasil.setText("-".equals(b.hasil()) ? "" : b.hasil());
        tindakLanjut.setText("-".equals(b.tindakLanjut()) ? "" : b.tindakLanjut());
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
            JenisBimbingan j = (JenisBimbingan) jenis.getSelectedItem();
            long idGuru = Session.pengguna() == null ? 0 : Session.pengguna().idGuru();
            String no = nomor.getText().trim().isEmpty()
                    ? BimbinganDao.nomorBerikutnya() : nomor.getText();
            BimbinganDao.simpan(no, s.id(), idGuru, j.id(), tgl, tujuan.getText(),
                    catatan.getText(), hasil.getText(), tindakLanjut.getText());
            reset();
            muat();
            CrudPageSupport.info(this, "Data bimbingan berhasil disimpan.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubah() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data bimbingan pada tabel terlebih dahulu.");
            return;
        }
        LocalDate tgl = bacaTanggal();
        if (tgl == null || !validasi()) {
            return;
        }
        try {
            Siswa s = (Siswa) siswa.getSelectedItem();
            JenisBimbingan j = (JenisBimbingan) jenis.getSelectedItem();
            long idGuru = Session.pengguna() == null ? 0 : Session.pengguna().idGuru();
            BimbinganDao.ubah(idTerpilih, nomor.getText(), s.id(), idGuru, j.id(), tgl,
                    tujuan.getText(), catatan.getText(), hasil.getText(), tindakLanjut.getText());
            reset();
            muat();
            CrudPageSupport.info(this, "Data bimbingan berhasil diubah.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void hapus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data bimbingan pada tabel terlebih dahulu.");
            return;
        }
        if (!CrudPageSupport.konfirmasi(this, "Hapus data bimbingan terpilih?")) {
            return;
        }
        try {
            BimbinganDao.hapus(idTerpilih);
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
            CrudPageSupport.info(this, "Format tanggal harus dd/MM/yyyy.");
            tanggal.requestFocus();
            return null;
        }
    }

    private boolean validasi() {
        if (siswa.getSelectedItem() == null || jenis.getSelectedItem() == null) {
            CrudPageSupport.info(this, "Siswa dan jenis bimbingan wajib dipilih.");
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        nomor.setText(BimbinganDao.nomorBerikutnya());
        if (siswa.getItemCount() > 0) {
            siswa.setSelectedIndex(0);
        }
        if (jenis.getItemCount() > 0) {
            jenis.setSelectedIndex(0);
        }
        tanggal.setText(TANGGAL.format(LocalDate.now()));
        tujuan.setText("");
        catatan.setText("");
        hasil.setText("");
        tindakLanjut.setText("");
        tabel.clearSelection();
        tujuan.requestFocus();
    }

    @Override
    public String title() {
        return "Bimbingan Siswa";
    }

    @Override
    public String subtitle() {
        return "Kelola sesi konseling dan bimbingan siswa (data rahasia).";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muatReferensi();
        muat();
        if (nomor.getText().isBlank()) {
            nomor.setText(BimbinganDao.nomorBerikutnya());
        }
    }
}
