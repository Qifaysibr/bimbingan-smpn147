package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.GuruDao;
import com.smpn147.bimbingan.model.Models.Guru;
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

/** Halaman Data Guru: CRUD data guru dan tenaga kependidikan. */
public class GuruPage extends JPanel implements Page {

    private final JTextField nip = FormKit.field();
    private final JTextField nama = FormKit.field();
    private final JTextField telepon = FormKit.field();
    private final JTextField jabatan = FormKit.field();
    private final JComboBox<String> jenisKelamin = FormKit.combo("L", "P");
    private final JComboBox<String> status = FormKit.combo("AKTIF", "TIDAK_AKTIF");
    private final PlaceholderTextField cari = new PlaceholderTextField();

    private final DefaultTableModel model = Ui.model(
            new String[]{"NIP", "Nama guru", "JK", "Jabatan", "Telepon", "Status"});
    private final JTable tabel = Ui.table(model, 32);

    private final List<Guru> data = new ArrayList<>();
    private long idTerpilih;

    public GuruPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
    }

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("NIP", nip);
        grid.add("Nama lengkap", nama);
        grid.add("Jenis kelamin", jenisKelamin);
        grid.add("Jabatan", jabatan);
        grid.add("No. telepon", telepon);
        grid.add("Status", status);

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
        return CrudPageSupport.kartuForm("Form Data Guru", "Isi data guru lalu simpan", isi);
    }

    private JComponent bangunDaftar() {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });
        return CrudPageSupport.kartuDaftar("Daftar Guru", "Klik baris untuk mengubah data",
                CrudPageSupport.pencarian(cari, "Cari nama atau NIP", this::muat, () -> {
                    cari.setText("");
                    muat();
                }), tabel);
    }

    private void muat() {
        try {
            data.clear();
            data.addAll(GuruDao.cari(cari.getText()));
            model.setRowCount(0);
            for (Guru g : data) {
                model.addRow(new Object[]{g.nip(), g.nama(), g.jenisKelamin(), g.jabatan(),
                    g.noTelepon(), g.status()});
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
        Guru g = data.get(baris);
        idTerpilih = g.id();
        nip.setText(g.nip());
        nama.setText(g.nama());
        CrudPageSupport.pilihCombo(jenisKelamin, g.jenisKelamin());
        jabatan.setText("-".equals(g.jabatan()) ? "" : g.jabatan());
        telepon.setText("-".equals(g.noTelepon()) ? "" : g.noTelepon());
        CrudPageSupport.pilihCombo(status, g.status());
    }

    private void simpan() {
        if (!validasi()) {
            return;
        }
        try {
            GuruDao.simpan(nip.getText(), nama.getText(), (String) jenisKelamin.getSelectedItem(),
                    telepon.getText(), jabatan.getText(), (String) status.getSelectedItem());
            reset();
            muat();
            CrudPageSupport.info(this, "Data guru berhasil disimpan.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubah() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data guru pada tabel terlebih dahulu.");
            return;
        }
        if (!validasi()) {
            return;
        }
        try {
            GuruDao.ubah(idTerpilih, nip.getText(), nama.getText(),
                    (String) jenisKelamin.getSelectedItem(), telepon.getText(), jabatan.getText(),
                    (String) status.getSelectedItem());
            reset();
            muat();
            CrudPageSupport.info(this, "Data guru berhasil diubah.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void hapus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih data guru pada tabel terlebih dahulu.");
            return;
        }
        if (!CrudPageSupport.konfirmasi(this, "Hapus data guru terpilih?")) {
            return;
        }
        try {
            GuruDao.hapus(idTerpilih);
            reset();
            muat();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private boolean validasi() {
        if (nama.getText().trim().isEmpty()) {
            CrudPageSupport.info(this, "Nama guru wajib diisi.");
            nama.requestFocus();
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        nip.setText("");
        nama.setText("");
        telepon.setText("");
        jabatan.setText("");
        jenisKelamin.setSelectedIndex(0);
        status.setSelectedIndex(0);
        tabel.clearSelection();
        nama.requestFocus();
    }

    @Override
    public String title() {
        return "Data Guru";
    }

    @Override
    public String subtitle() {
        return "Kelola data guru dan tenaga kependidikan.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muat();
    }
}
