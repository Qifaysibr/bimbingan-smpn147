package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.model.Models.StatusPerilaku;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.PlaceholderTextField;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Halaman Status Perilaku: master status/kategori perilaku siswa. */
public class StatusPerilakuPage extends JPanel implements Page {

    private final JTextField kode = FormKit.field();
    private final JTextField nama = FormKit.field();
    private final JComboBox<String> kategori = FormKit.combo("POSITIF", "PEMANTAUAN");
    private final JTextArea deskripsi = FormKit.area(2);
    private final JCheckBox aktif = new JCheckBox("Status ini dapat dipakai", true);
    private final PlaceholderTextField cari = new PlaceholderTextField();

    private final DefaultTableModel model = Ui.model(
            new String[]{"Kode", "Nama status", "Kategori", "Aktif", "Deskripsi"});
    private final JTable tabel = Ui.table(model, 32);

    private final List<StatusPerilaku> data = new ArrayList<>();
    private long idTerpilih;

    public StatusPerilakuPage() {
        setLayout(new BorderLayout());
        setOpaque(true);
        aktif.setOpaque(false);
        aktif.setFont(com.smpn147.bimbingan.ui.Theme.font(11, java.awt.Font.PLAIN));
        add(CrudPageSupport.halaman(bangunForm(), bangunDaftar()), BorderLayout.CENTER);
    }

    private JComponent bangunForm() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("Kode status", kode);
        grid.add("Nama status", nama);
        grid.add("Kategori", kategori);
        grid.add("Deskripsi", FormKit.areaScroll(deskripsi, 46));

        AppButton simpan = FormKit.primary("Simpan", Icons.Type.SAVE);
        simpan.addActionListener(e -> simpan());
        AppButton ubah = FormKit.secondary("Ubah", Icons.Type.EDIT);
        ubah.addActionListener(e -> ubah());
        AppButton hapus = FormKit.danger("Hapus", Icons.Type.TRASH);
        hapus.addActionListener(e -> hapus());
        AppButton baru = FormKit.soft("Baru", Icons.Type.PLUS);
        baru.addActionListener(e -> reset());

        isi.add(grid, BorderLayout.CENTER);
        JPanel bawah = Ui.vbox();
        bawah.add(aktif);
        JPanel aksi = Ui.panel(null);
        aksi.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 8));
        aksi.add(simpan);
        aksi.add(ubah);
        aksi.add(hapus);
        aksi.add(baru);
        bawah.add(aksi);
        isi.add(bawah, BorderLayout.SOUTH);
        return CrudPageSupport.kartuForm("Form Status Perilaku", "Master kategori perilaku", isi);
    }

    private JComponent bangunDaftar() {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });
        return CrudPageSupport.kartuDaftar("Daftar Status Perilaku",
                "Kategori POSITIF dan PEMANTAUAN",
                CrudPageSupport.pencarian(cari, "Cari status perilaku", this::muat, () -> {
                    cari.setText("");
                    muat();
                }), tabel);
    }

    private void muat() {
        try {
            String kunci = cari.getText().trim().toLowerCase();
            data.clear();
            model.setRowCount(0);
            for (StatusPerilaku s : ReferensiDao.statusPerilaku(true)) {
                if (!kunci.isEmpty()
                        && !s.nama().toLowerCase().contains(kunci)
                        && !s.kode().toLowerCase().contains(kunci)) {
                    continue;
                }
                data.add(s);
                model.addRow(new Object[]{s.kode(), s.nama(), s.kategori(),
                    s.aktif() ? "Ya" : "Tidak", s.deskripsi()});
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
        StatusPerilaku s = data.get(baris);
        idTerpilih = s.id();
        kode.setText(s.kode());
        nama.setText(s.nama());
        CrudPageSupport.pilihCombo(kategori, s.kategori());
        deskripsi.setText(s.deskripsi());
        aktif.setSelected(s.aktif());
    }

    private void simpan() {
        if (!validasi()) {
            return;
        }
        try {
            ReferensiDao.simpanStatus(kode.getText(), nama.getText(),
                    (String) kategori.getSelectedItem(), deskripsi.getText(), aktif.isSelected());
            reset();
            muat();
            CrudPageSupport.info(this, "Status perilaku berhasil disimpan.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubah() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih status perilaku pada tabel terlebih dahulu.");
            return;
        }
        if (!validasi()) {
            return;
        }
        try {
            ReferensiDao.ubahStatus(idTerpilih, kode.getText(), nama.getText(),
                    (String) kategori.getSelectedItem(), deskripsi.getText(), aktif.isSelected());
            reset();
            muat();
            CrudPageSupport.info(this, "Status perilaku berhasil diubah.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void hapus() {
        if (idTerpilih == 0) {
            CrudPageSupport.info(this, "Pilih status perilaku pada tabel terlebih dahulu.");
            return;
        }
        try {
            long dipakai = ReferensiDao.pemakaianStatus(idTerpilih);
            if (dipakai > 0) {
                CrudPageSupport.info(this, "Status ini dipakai pada " + dipakai
                        + " catatan sehingga tidak dapat dihapus. Nonaktifkan saja.");
                return;
            }
            if (!CrudPageSupport.konfirmasi(this, "Hapus status perilaku terpilih?")) {
                return;
            }
            ReferensiDao.hapusStatus(idTerpilih);
            reset();
            muat();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private boolean validasi() {
        if (kode.getText().trim().isEmpty() || nama.getText().trim().isEmpty()) {
            CrudPageSupport.info(this, "Kode dan nama status wajib diisi.");
            kode.requestFocus();
            return false;
        }
        return true;
    }

    private void reset() {
        idTerpilih = 0;
        kode.setText("");
        nama.setText("");
        kategori.setSelectedIndex(0);
        deskripsi.setText("");
        aktif.setSelected(true);
        tabel.clearSelection();
        kode.requestFocus();
    }

    @Override
    public String title() {
        return "Status Perilaku";
    }

    @Override
    public String subtitle() {
        return "Master kategori perilaku siswa (positif dan pemantauan).";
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
