package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.KelasDao;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.model.Models.Guru;
import com.smpn147.bimbingan.model.Models.Kelas;
import com.smpn147.bimbingan.model.Models.TahunAjaran;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.PlaceholderTextField;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Halaman Data Kelas: CRUD rombongan belajar dan wali kelas. */
public class KelasPage extends JPanel implements Page {

    private final JTextField kode = FormKit.field();
    private final JTextField nama = FormKit.field();
    private final JComboBox<String> tingkat = FormKit.combo("VII", "VIII", "IX");
    private final JComboBox<Guru> wali = FormKit.combo(new ArrayList<Guru>());
    private final JComboBox<TahunAjaran> tahun = FormKit.combo(new ArrayList<TahunAjaran>());
    private final PlaceholderTextField cari = new PlaceholderTextField();

    private final DefaultTableModel model = Ui.model(
            new String[]{"Kode", "Nama kelas", "Tingkat", "Wali kelas", "Tahun ajaran"});
    private final JTable tabel = Ui.table(model, 32);

    private final List<Kelas> data = new ArrayList<>();
    private long idTerpilih;

    public KelasPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
        muatReferensi();
    }

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("Kode kelas", kode);
        grid.add("Nama kelas", nama);
        grid.add("Tingkat", tingkat);
        grid.add("Wali kelas", wali);
        grid.add("Tahun ajaran", tahun);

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
        aksi.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 8));
        aksi.add(simpan);
        aksi.add(ubah);
        aksi.add(hapus);
        aksi.add(baru);
        isi.add(aksi, BorderLayout.SOUTH);
        return CrudPageSupport.kartuForm("Form Data Kelas", "Isi data kelas lalu simpan", isi);
    }

    private JComponent bangunDaftar() {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });
        javax.swing.JPanel barisCari = CrudPageSupport.pencarian(cari, "Cari kode atau nama kelas",
                this::muat, () -> {
                    cari.setText("");
                    muat();
                });
        com.smpn147.bimbingan.ui.AppButton tahunAjaran = FormKit.secondary("Tahun ajaran aktif",
                Icons.Type.CALENDAR);
        tahunAjaran.setToolTipText("Buat atau ganti tahun ajaran & semester yang aktif");
        tahunAjaran.addActionListener(e -> {
            if (ImporSiswaDialog.aturTahunAjaran(this)) {
                refresh();
            }
        });
        barisCari.add(tahunAjaran, java.awt.BorderLayout.EAST);
        return CrudPageSupport.kartuDaftar("Daftar Kelas", "Klik baris untuk mengubah data",
                barisCari, tabel);
    }

    private void muatReferensi() {
        try {
            CrudPageSupport.isiCombo(wali, GuruDaoSemua());
            CrudPageSupport.isiCombo(tahun, ReferensiDao.tahunAjaran());
            TahunAjaran aktif = ReferensiDao.tahunAjaranAktif();
            if (aktif != null) {
                CrudPageSupport.pilihCombo(tahun, aktif);
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private static List<Guru> GuruDaoSemua() {
        return com.smpn147.bimbingan.dao.GuruDao.semua();
    }

    private void muat() {
        try {
            data.clear();
            data.addAll(KelasDao.cari(cari.getText()));
            model.setRowCount(0);
            for (Kelas k : data) {
                model.addRow(new Object[]{k.kode(), k.nama(), k.tingkat(), k.waliKelas(),
                    k.tahunAjaran()});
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
        Kelas k = data.get(baris);
        idTerpilih = k.id();
        kode.setText(k.kode());
        nama.setText(k.nama());
        CrudPageSupport.pilihCombo(tingkat, k.tingkat());
        for (int i = 0; i < wali.getItemCount(); i++) {
            if (wali.getItemAt(i).nama().equals(k.waliKelas())) {
                wali.setSelectedIndex(i);
                break;
            }
        }
    }

    private void simpan() {
        if (!validasi()) {
            return;
        }
        try {
            TahunAjaran ta = (TahunAjaran) tahun.getSelectedItem();
            if (ta == null) {
                CrudPageSupport.info(this, "Belum ada tahun ajaran. Tambahkan pada menu Kelas "
                        + "atau jalankan sql/02_seed_demo.sql.");
                return;
            }
            Guru waliTerpilih = (Guru) wali.getSelectedItem();
            Long idWali = waliTerpilih == null ? null : waliTerpilih.id();
            KelasDao.simpan(kode.getText(), nama.getText(), (String) tingkat.getSelectedItem(),
                    idWali, ta.id());
            reset();
            muat();
            CrudPageSupport.info(this, "Data kelas berhasil disimpan.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubah() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data kelas pada tabel terlebih dahulu.");
            return;
        }
        if (!validasi()) {
            return;
        }
        try {
            TahunAjaran ta = (TahunAjaran) tahun.getSelectedItem();
            if (ta == null) {
                CrudPageSupport.info(this, "Tahun ajaran belum dipilih.");
                return;
            }
            Guru waliTerpilih = (Guru) wali.getSelectedItem();
            Long idWali = waliTerpilih == null ? null : waliTerpilih.id();
            KelasDao.ubah(idTerpilih, kode.getText(), nama.getText(),
                    (String) tingkat.getSelectedItem(), idWali, ta.id());
            reset();
            muat();
            CrudPageSupport.info(this, "Data kelas berhasil diubah.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void hapus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data kelas pada tabel terlebih dahulu.");
            return;
        }
        try {
            long jumlah = KelasDao.siswaDiKelas(idTerpilih);
            if (jumlah > 0) {
                CrudPageSupport.info(this, "Kelas masih memiliki " + jumlah
                        + " siswa aktif sehingga tidak dapat dihapus.");
                return;
            }
            if (!CrudPageSupport.konfirmasi(this, "Hapus kelas terpilih?")) {
                return;
            }
            KelasDao.hapus(idTerpilih);
            reset();
            muat();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private boolean validasi() {
        if (kode.getText().trim().isEmpty() || nama.getText().trim().isEmpty()) {
            CrudPageSupport.info(this, "Kode dan nama kelas wajib diisi.");
            kode.requestFocus();
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        kode.setText("");
        nama.setText("");
        tingkat.setSelectedIndex(0);
        tabel.clearSelection();
        kode.requestFocus();
    }

    @Override
    public String title() {
        return "Data Kelas";
    }

    @Override
    public String subtitle() {
        return "Kelola rombongan belajar dan wali kelas setiap tahun ajaran.";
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
