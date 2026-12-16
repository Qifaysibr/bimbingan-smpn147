package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.dao.SiswaDao;
import com.smpn147.bimbingan.model.Models.KelasAjaran;
import com.smpn147.bimbingan.model.Models.Siswa;
import com.smpn147.bimbingan.model.Models.TahunAjaran;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.PlaceholderTextField;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Halaman Data Siswa: CRUD siswa, penempatan kelas, dan pintu ke detail siswa. */
public class SiswaPage extends JPanel implements Page {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JTextField nis = FormKit.field();
    private final JTextField nisn = FormKit.field();
    private final JTextField nama = FormKit.field();
    private final JComboBox<String> jenisKelamin = FormKit.combo("L", "P");
    private final JTextField tempatLahir = FormKit.field();
    private final JTextField tanggalLahir = FormKit.field();
    private final JComboBox<KelasAjaran> kelas = FormKit.combo(new ArrayList<KelasAjaran>());
    private final JComboBox<String> status = FormKit.combo("AKTIF", "PINDAH", "LULUS");
    private final JTextField telepon = FormKit.field();
    private final JTextArea alamat = FormKit.area(3);

    private final PlaceholderTextField cari = new PlaceholderTextField();
    private final DefaultTableModel model = Ui.model(
            new String[]{"NIS", "NISN", "Nama siswa", "JK", "Kelas", "Status"});
    private final JTable tabel = Ui.table(model, 32);

    private final List<Siswa> data = new ArrayList<>();
    private long idTerpilih;

    public SiswaPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
    }

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(2);
        grid.add("NIS", nis);
        grid.add("NISN", nisn);
        grid.add("Nama siswa", nama, 2);
        grid.add("Jenis kelamin", jenisKelamin);
        grid.add("Tanggal lahir", tanggalLahir);
        grid.add("Tempat lahir", tempatLahir);
        grid.add("Kelas", kelas);
        grid.add("Status siswa", status);
        grid.add("No. telepon wali", telepon);
        grid.add("Alamat", FormKit.areaScroll(alamat, 54), 2);

        AppButton simpan = FormKit.primary("Simpan", Icons.Type.SAVE);
        simpan.addActionListener(e -> simpan());
        AppButton ubah = FormKit.secondary("Ubah", Icons.Type.EDIT);
        ubah.addActionListener(e -> ubah());
        AppButton hapus = FormKit.danger("Hapus", Icons.Type.TRASH);
        hapus.addActionListener(e -> hapus());
        AppButton baru = FormKit.soft("Baru", Icons.Type.PLUS);
        baru.addActionListener(e -> reset());
        AppButton detail = FormKit.secondary("Detail", Icons.Type.EYE);
        detail.addActionListener(e -> bukaDetail());

        isi.add(grid, BorderLayout.CENTER);
        JPanel aksi = Ui.panel(null);
        aksi.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 8));
        aksi.add(simpan);
        aksi.add(ubah);
        aksi.add(hapus);
        aksi.add(baru);
        aksi.add(detail);
        isi.add(aksi, BorderLayout.SOUTH);

        tanggalLahir.setToolTipText("Format dd/MM/yyyy, contoh 14/03/2011");
        return CrudPageSupport.kartuForm("Form Data Siswa", "Isi data siswa lalu simpan", isi);
    }

    private JComponent bangunDaftar() {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    bukaDetail();
                }
            }
        });
        JPanel barisCari = CrudPageSupport.pencarian(cari, "Cari nama, NIS, atau NISN", this::muat,
                () -> {
                    cari.setText("");
                    muat();
                });
        AppButton impor = FormKit.secondary("Impor Excel", Icons.Type.FILE);
        impor.setToolTipText("Masukkan banyak siswa sekaligus dari file Excel / CSV");
        impor.addActionListener(e -> bukaImpor());
        barisCari.add(impor, BorderLayout.EAST);
        return CrudPageSupport.kartuDaftar("Daftar Siswa", "Klik dua kali untuk melihat detail",
                barisCari, tabel);
    }

    private void bukaImpor() {
        ImporSiswaDialog dialog = new ImporSiswaDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
        if (dialog.berhasil()) {
            refresh();
        }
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
            data.addAll(SiswaDao.cari(cari.getText()));
            model.setRowCount(0);
            for (Siswa s : data) {
                model.addRow(new Object[]{s.nis(), s.nisn(), s.nama(), s.jenisKelamin(),
                    s.kelas(), s.status()});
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
        Siswa s = data.get(baris);
        idTerpilih = s.id();
        nis.setText(s.nis());
        nisn.setText("-".equals(s.nisn()) ? "" : s.nisn());
        nama.setText(s.nama());
        CrudPageSupport.pilihCombo(jenisKelamin, s.jenisKelamin());
        tempatLahir.setText("-".equals(s.tempatLahir()) ? "" : s.tempatLahir());
        tanggalLahir.setText(s.tanggalLahir() == null ? "" : TANGGAL.format(s.tanggalLahir()));
        telepon.setText("-".equals(s.noTeleponWali()) ? "" : s.noTeleponWali());
        alamat.setText("-".equals(s.alamat()) ? "" : s.alamat());
        CrudPageSupport.pilihCombo(status, s.status());
        for (int i = 0; i < kelas.getItemCount(); i++) {
            if (kelas.getItemAt(i).kodeKelas().equals(s.kelas())) {
                kelas.setSelectedIndex(i);
                break;
            }
        }
    }

    private void simpan() {
        LocalDate tanggal = bacaTanggal();
        if (tanggal == null || !validasi()) {
            return;
        }
        try {
            KelasAjaran k = (KelasAjaran) kelas.getSelectedItem();
            SiswaDao.simpan(nis.getText(), nisn.getText(), nama.getText(),
                    (String) jenisKelamin.getSelectedItem(), tempatLahir.getText(), tanggal,
                    alamat.getText(), telepon.getText(), (String) status.getSelectedItem(),
                    k == null ? null : k.id());
            reset();
            muat();
            CrudPageSupport.info(this, "Data siswa berhasil disimpan.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubah() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data siswa pada tabel terlebih dahulu.");
            return;
        }
        LocalDate tanggal = bacaTanggal();
        if (tanggal == null || !validasi()) {
            return;
        }
        try {
            KelasAjaran k = (KelasAjaran) kelas.getSelectedItem();
            SiswaDao.ubah(idTerpilih, nis.getText(), nisn.getText(), nama.getText(),
                    (String) jenisKelamin.getSelectedItem(), tempatLahir.getText(), tanggal,
                    alamat.getText(), telepon.getText(), (String) status.getSelectedItem(),
                    k == null ? null : k.id());
            reset();
            muat();
            CrudPageSupport.info(this, "Data siswa berhasil diubah.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void hapus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data siswa pada tabel terlebih dahulu.");
            return;
        }
        if (!CrudPageSupport.konfirmasi(this,
                "Hapus data siswa ini? Riwayat perilaku dan bimbingan harus dihapus lebih dulu.")) {
            return;
        }
        try {
            SiswaDao.hapus(idTerpilih);
            reset();
            muat();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void bukaDetail() {
        int baris = tabel.getSelectedRow();
        if (baris < 0 || baris >= data.size()) {
            CrudPageSupport.info(this, "Pilih siswa pada tabel terlebih dahulu.");
            return;
        }
        Siswa siswa = data.get(baris);
        try {
            new SiswaDetailDialog((JFrame) SwingUtilities.getWindowAncestor(this), siswa)
                    .setVisible(true);
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private LocalDate bacaTanggal() {
        String teks = tanggalLahir.getText().trim();
        if (teks.isEmpty()) {
            CrudPageSupport.info(this, "Tanggal lahir wajib diisi (format dd/MM/yyyy).");
            tanggalLahir.requestFocus();
            return null;
        }
        try {
            return LocalDate.parse(teks, TANGGAL);
        } catch (DateTimeParseException e) {
            CrudPageSupport.info(this, "Format tanggal lahir harus dd/MM/yyyy, contoh 14/03/2011.");
            tanggalLahir.requestFocus();
            return null;
        }
    }

    private boolean validasi() {
        if (nis.getText().trim().isEmpty() || nama.getText().trim().isEmpty()) {
            CrudPageSupport.info(this, "NIS dan nama siswa wajib diisi.");
            nis.requestFocus();
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        nis.setText("");
        nisn.setText("");
        nama.setText("");
        jenisKelamin.setSelectedIndex(0);
        tempatLahir.setText("");
        tanggalLahir.setText("");
        telepon.setText("");
        alamat.setText("");
        status.setSelectedIndex(0);
        if (kelas.getItemCount() > 0) {
            kelas.setSelectedIndex(0);
        }
        tabel.clearSelection();
        nis.requestFocus();
    }

    @Override
    public String title() {
        return "Data Siswa";
    }

    @Override
    public String subtitle() {
        return "Kelola data siswa dan lihat detail profil setiap siswa.";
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
