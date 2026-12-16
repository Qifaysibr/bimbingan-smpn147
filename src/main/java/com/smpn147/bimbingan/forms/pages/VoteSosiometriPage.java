package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import com.smpn147.bimbingan.model.Models.PertanyaanSosiometri;
import com.smpn147.bimbingan.model.Models.PesertaSosiometri;
import com.smpn147.bimbingan.model.Models.VoteSosiometri;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.PlaceholderTextField;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Halaman Vote Sosiometri: mencatat pilihan siswa terhadap teman sekelas.
 *
 * <p>Setiap vote disimpan ke {@code tb_sosiometri_jawaban} (pemilih) dan
 * {@code tb_sosiometri_pilihan} (teman yang dipilih), sehingga hubungan antar
 * siswa langsung muncul sebagai garis pada halaman Diagram Sosiometri.</p>
 */
public class VoteSosiometriPage extends JPanel implements Page {

    private final JComboBox<KegiatanSosiometri> kegiatan =
            FormKit.combo(new ArrayList<KegiatanSosiometri>());
    private final JComboBox<PesertaSosiometri> pemilih =
            FormKit.combo(new ArrayList<PesertaSosiometri>());
    private final JComboBox<PertanyaanSosiometri> jenis =
            FormKit.combo(new ArrayList<PertanyaanSosiometri>());
    private final JTextField alasan = FormKit.field();
    private final PlaceholderTextField cari = new PlaceholderTextField();
    private final PlaceholderTextField cariVote = new PlaceholderTextField();

    private final JLabel infoKegiatan = Ui.label("Pilih kegiatan sosiometri terlebih dahulu.",
            10.5, Font.PLAIN, Theme.MUTED);
    private final JLabel statusPemilih = Ui.label("Belum ada pemilih dipilih.",
            10.5, Font.BOLD, Theme.PRIMARY_DEEP);
    private final JLabel hitung = Ui.label("0 dipilih", 11, Font.BOLD, Theme.SLATE_600);

    private final JPanel daftarTeman = new JPanel();
    private final Map<Long, JCheckBox> kotak = new LinkedHashMap<>();
    private final List<PesertaSosiometri> peserta = new ArrayList<>();

    private final DefaultTableModel modelVote = Ui.model(
            new String[]{"Pemilih", "Pertanyaan", "Memilih", "Alasan", "Waktu"});
    private final JTable tabelVote = Ui.table(modelVote, 30);
    private final List<VoteSosiometri> dataVote = new ArrayList<>();
    /** Baris yang sedang tampil di tabel (setelah pencarian), sejajar dengan modelVote. */
    private final List<VoteSosiometri> barisVote = new ArrayList<>();

    private PertanyaanSosiometri pertanyaan;
    private boolean memuat;

    public VoteSosiometriPage() {
        setLayout(new BorderLayout(0, 12));
        setOpaque(true);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(bangunKontrol(), BorderLayout.NORTH);
        add(bangunIsi(), BorderLayout.CENTER);

        kegiatan.addActionListener(e -> {
            if (!memuat) {
                muatKegiatanData();
            }
        });
        pemilih.addActionListener(e -> {
            if (!memuat) {
                susunDaftarTeman();
                tampilkanPilihanTersimpan();
            }
        });
        jenis.addActionListener(e -> {
            if (!memuat) {
                pertanyaan = (PertanyaanSosiometri) jenis.getSelectedItem();
                perbaruiInfo();
                tampilkanPilihanTersimpan();
            }
        });
        cari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                susunDaftarTeman();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                susunDaftarTeman();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                susunDaftarTeman();
            }
        });
    }

    // ---------------------------------------------------------------- tampilan

    private JComponent bangunKontrol() {
        JPanel baris = Ui.panel(new BorderLayout(10, 0));

        JPanel kiri = Ui.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        kiri.add(Ui.label("Kegiatan", 10.5, Font.BOLD, Theme.SLATE_600));
        kegiatan.setPreferredSize(new Dimension(320, Theme.scaled(32)));
        kiri.add(kegiatan);

        AppButton muat = FormKit.secondary("Muat ulang", Icons.Type.REFRESH);
        muat.addActionListener(e -> refresh());

        JPanel kanan = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        kanan.add(muat);

        baris.add(kiri, BorderLayout.WEST);
        baris.add(kanan, BorderLayout.EAST);

        JPanel pembungkus = Ui.panel(new BorderLayout(0, 6));
        pembungkus.add(baris, BorderLayout.NORTH);
        pembungkus.add(infoKegiatan, BorderLayout.SOUTH);
        return pembungkus;
    }

    private JComponent bangunIsi() {
        JSplitPane atas = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                kartuPemilih(), kartuPilihTeman());
        atas.setResizeWeight(0.42);
        atas.setBorder(null);
        atas.setOpaque(false);
        atas.setDividerSize(10);

        JSplitPane isi = new JSplitPane(JSplitPane.VERTICAL_SPLIT, atas, kartuVoteTercatat());
        isi.setResizeWeight(0.66);
        isi.setBorder(null);
        isi.setOpaque(false);
        isi.setDividerSize(10);
        return isi;
    }

    private JComponent kartuPemilih() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));

        FormKit.FormGrid grid = new FormKit.FormGrid(1);
        grid.add("Siswa pemilih", pemilih);
        grid.add("Pertanyaan", jenis);
        grid.add("Alasan (untuk teman yang dicentang)", alasan);
        isi.add(grid, BorderLayout.CENTER);

        JPanel bawah = Ui.panel(new BorderLayout(0, 8));
        bawah.add(statusPemilih, BorderLayout.NORTH);

        AppButton simpan = FormKit.primary("Simpan vote", Icons.Type.SAVE);
        simpan.addActionListener(e -> simpanVote());
        AppButton kosongkan = FormKit.danger("Kosongkan vote siswa", Icons.Type.TRASH);
        kosongkan.addActionListener(e -> kosongkanVoteSiswa());

        JPanel aksi = Ui.panel(null);
        aksi.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 0));
        aksi.add(simpan);
        aksi.add(kosongkan);
        bawah.add(aksi, BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);

        JLabel petunjuk = Ui.label("Simpan vote untuk tiap pertanyaan satu per satu. "
                + "Alasan per teman bisa diubah di tabel bawah.",
                9.5, Font.PLAIN, Theme.MUTED);
        petunjuk.setBorder(new EmptyBorder(6, 2, 0, 0));

        JPanel kartu = FormKit.card("Langkah 1 - Pilih Pemilih", Icons.Type.USER,
                "Vote dicatat atas nama siswa yang dipilih", isi);
        JPanel bungkus = Ui.panel(new BorderLayout());
        bungkus.add(kartu, BorderLayout.CENTER);
        bungkus.add(petunjuk, BorderLayout.SOUTH);
        bungkus.setPreferredSize(new Dimension(360, 0));
        return bungkus;
    }

    private JComponent kartuPilihTeman() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));

        JPanel barisCari = Ui.panel(new BorderLayout(8, 0));
        cari.setPreferredSize(new Dimension(200, Theme.scaled(32)));
        cari.setPlaceholder("Cari nama teman...");
        barisCari.add(cari, BorderLayout.CENTER);
        barisCari.add(hitung, BorderLayout.EAST);
        isi.add(barisCari, BorderLayout.NORTH);

        daftarTeman.setOpaque(true);
        daftarTeman.setBackground(java.awt.Color.WHITE);
        daftarTeman.setLayout(new BoxLayout(daftarTeman, BoxLayout.Y_AXIS));
        daftarTeman.setBorder(new EmptyBorder(4, 4, 4, 4));

        JScrollPane scroll = new JScrollPane(daftarTeman);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(java.awt.Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        isi.add(scroll, BorderLayout.CENTER);

        JLabel petunjuk = Ui.label("Centang teman yang dipilih, lalu tekan Simpan vote. "
                + "Hubungan langsung tampil pada menu Diagram Sosiometri.",
                9.5, Font.PLAIN, Theme.MUTED);
        isi.add(petunjuk, BorderLayout.SOUTH);

        return FormKit.card("Langkah 2 - Pilih Teman", Icons.Type.USERS,
                "Klik nama siswa untuk memberi vote", isi);
    }

    private JComponent kartuVoteTercatat() {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        isi.add(CrudPageSupport.pencarian(cariVote, "Cari nama pemilih atau teman",
                this::muatVote, () -> {
                    cariVote.setText("");
                    muatVote();
                }), BorderLayout.NORTH);

        JPanel bungkus = Ui.panel(new BorderLayout());
        bungkus.setBackground(java.awt.Color.WHITE);
        JScrollPane scroll = Ui.scroll(tabelVote);
        scroll.getViewport().setBackground(java.awt.Color.WHITE);
        bungkus.add(scroll, BorderLayout.CENTER);
        isi.add(bungkus, BorderLayout.CENTER);

        AppButton ubahAlasan = FormKit.secondary("Ubah alasan", Icons.Type.EDIT);
        ubahAlasan.addActionListener(e -> ubahAlasanTerpilih());
        AppButton hapus = FormKit.danger("Hapus vote terpilih", Icons.Type.TRASH);
        hapus.addActionListener(e -> hapusVoteTerpilih());
        JPanel aksi = Ui.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        aksi.add(ubahAlasan);
        aksi.add(hapus);
        isi.add(aksi, BorderLayout.SOUTH);

        return FormKit.card("Vote Tercatat", Icons.Type.TABLE,
                "Daftar siswa yang sudah memilih teman", isi);
    }

    // ------------------------------------------------------------------- data

    private void muatKegiatan() {
        memuat = true;
        try {
            KegiatanSosiometri dipilih = (KegiatanSosiometri) kegiatan.getSelectedItem();
            kegiatan.removeAllItems();
            for (KegiatanSosiometri k : SosiometriDao.semua()) {
                kegiatan.addItem(k);
            }
            if (dipilih != null) {
                for (int i = 0; i < kegiatan.getItemCount(); i++) {
                    if (kegiatan.getItemAt(i).id() == dipilih.id()) {
                        kegiatan.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        } finally {
            memuat = false;
        }
    }

    private void muatKegiatanData() {
        kegiatanDipilihBerubah();
        muatVote();
    }

    private void kegiatanDipilihBerubah() {
        memuat = true;
        try {
            kotak.clear();
            peserta.clear();
            daftarTeman.removeAll();
            pertanyaan = null;
            jenis.removeAllItems();

            KegiatanSosiometri k = (KegiatanSosiometri) kegiatan.getSelectedItem();
            if (k == null) {
                infoKegiatan.setText("Belum ada kegiatan sosiometri. "
                        + "Tambahkan melalui menu Sosiometri.");
                pemilih.removeAllItems();
                statusPemilih.setText("Belum ada pemilih dipilih.");
                hitung.setText("0 dipilih");
                perbaruiTampilan();
                return;
            }

            for (PertanyaanSosiometri q : SosiometriDao.pertanyaanSemua(k.id())) {
                jenis.addItem(q);
            }
            pertanyaan = (PertanyaanSosiometri) jenis.getSelectedItem();
            peserta.addAll(SosiometriDao.peserta(k.id()));

            pemilih.removeAllItems();
            for (PesertaSosiometri p : peserta) {
                pemilih.addItem(p);
            }

            perbaruiInfo();
            susunDaftarTeman();
            tampilkanPilihanTersimpan();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        } finally {
            memuat = false;
        }
    }

    private void perbaruiInfo() {
        KegiatanSosiometri k = (KegiatanSosiometri) kegiatan.getSelectedItem();
        if (k == null) {
            return;
        }
        if (pertanyaan == null) {
            infoKegiatan.setText(k.nama() + " - " + k.kelas()
                    + " - kegiatan ini belum punya pertanyaan, vote belum bisa dicatat.");
        } else {
            infoKegiatan.setText(k.nama() + " - " + k.kelas() + " - " + pertanyaan.kriteria()
                    + " (" + pertanyaan.labelJenis().toLowerCase() + "): \""
                    + pertanyaan.pertanyaan() + "\" (maks " + pertanyaan.maksimal()
                    + ") - status " + k.status() + " - " + peserta.size() + " siswa.");
        }
        perbaruiTampilan();
    }

    private void susunDaftarTeman() {
        if (memuat) {
            return;
        }
        Map<Long, Boolean> dipilihSebelumnya = new LinkedHashMap<>();
        kotak.forEach((id, box) -> dipilihSebelumnya.put(id, box.isSelected()));
        kotak.clear();
        daftarTeman.removeAll();

        PesertaSosiometri diriSendiri = (PesertaSosiometri) pemilih.getSelectedItem();
        String kunci = cari.getText() == null ? "" : cari.getText().trim().toLowerCase();

        for (PesertaSosiometri p : peserta) {
            if (diriSendiri != null && p.id() == diriSendiri.id()) {
                continue;
            }
            if (!kunci.isEmpty() && !p.nama().toLowerCase().contains(kunci)
                    && !p.nis().toLowerCase().contains(kunci)) {
                continue;
            }
            JCheckBox box = new JCheckBox(p.toString());
            box.setOpaque(false);
            box.setFont(Theme.font(10.5, Font.PLAIN));
            box.setForeground(Theme.SLATE_700);
            box.setBorder(new EmptyBorder(3, 6, 3, 6));
            box.setSelected(Boolean.TRUE.equals(dipilihSebelumnya.get(p.id())));
            box.addActionListener(e -> pilihTeman(box));
            kotak.put(p.id(), box);

            JPanel baris = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            baris.setOpaque(false);
            baris.setAlignmentX(LEFT_ALIGNMENT);
            baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.scaled(26)));
            baris.add(box);
            daftarTeman.add(baris);
        }

        if (kotak.isEmpty()) {
            JLabel kosong = Ui.label(peserta.isEmpty()
                    ? "Kelas kegiatan ini belum memiliki siswa aktif."
                    : "Tidak ada teman yang cocok dengan kata kunci.",
                    10, Font.PLAIN, Theme.MUTED);
            kosong.setBorder(new EmptyBorder(8, 6, 8, 6));
            kosong.setAlignmentX(LEFT_ALIGNMENT);
            daftarTeman.add(kosong);
        }
        daftarTeman.add(Box.createVerticalGlue());
        perbaruiTampilan();
    }

    private void pilihTeman(JCheckBox box) {
        int maksimal = pertanyaan == null ? 0 : pertanyaan.maksimal();
        if (box.isSelected() && maksimal > 0 && jumlahTerpilih() > maksimal) {
            box.setSelected(false);
            CrudPageSupport.info(this, "Maksimal " + maksimal + " teman untuk \""
                    + pertanyaan.kriteria() + "\". Lepas salah satu pilihan dulu.");
        }
        perbaruiTampilan();
    }

    private int jumlahTerpilih() {
        return (int) kotak.values().stream().filter(JCheckBox::isSelected).count();
    }

    private void perbaruiTampilan() {
        int maksimal = pertanyaan == null ? 0 : pertanyaan.maksimal();
        hitung.setText(jumlahTerpilih() + " dipilih" + (maksimal > 0 ? " / " + maksimal : ""));
    }

    private void tampilkanPilihanTersimpan() {
        if (memuat) {
            return;
        }
        KegiatanSosiometri k = (KegiatanSosiometri) kegiatan.getSelectedItem();
        PesertaSosiometri p = (PesertaSosiometri) pemilih.getSelectedItem();
        if (k == null || p == null || pertanyaan == null) {
            statusPemilih.setText("Belum ada pemilih dipilih.");
            return;
        }
        try {
            List<Long> tersimpan = SosiometriDao.pilihanPemilihPertanyaan(pertanyaan.id(), p.id());
            kotak.forEach((id, box) -> box.setSelected(tersimpan.contains(id)));
            String label = "\"" + pertanyaan.kriteria() + "\"";
            statusPemilih.setText(tersimpan.isEmpty()
                    ? p.nama() + " belum menjawab " + label + "."
                    : p.nama() + " sudah memilih " + tersimpan.size() + " teman untuk " + label + ".");
            perbaruiTampilan();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void muatVote() {
        modelVote.setRowCount(0);
        dataVote.clear();
        barisVote.clear();
        KegiatanSosiometri k = (KegiatanSosiometri) kegiatan.getSelectedItem();
        if (k == null) {
            return;
        }
        try {
            String kunci = cariVote.getText() == null ? "" : cariVote.getText().trim().toLowerCase();
            dataVote.addAll(SosiometriDao.vote(k.id()));
            for (VoteSosiometri v : dataVote) {
                if (!kunci.isEmpty() && !v.pemilih().toLowerCase().contains(kunci)
                        && !v.dipilih().toLowerCase().contains(kunci)) {
                    continue;
                }
                barisVote.add(v);
                modelVote.addRow(new Object[]{v.pemilih(),
                    v.kriteria() + " (" + v.labelJenis().toLowerCase() + ")", v.dipilih(),
                    v.alasan() == null || v.alasan().isBlank() ? "-" : v.alasan(), v.waktu()});
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    // ------------------------------------------------------------------ aksi

    private void simpanVote() {
        KegiatanSosiometri k = (KegiatanSosiometri) kegiatan.getSelectedItem();
        PesertaSosiometri p = (PesertaSosiometri) pemilih.getSelectedItem();
        if (k == null || pertanyaan == null) {
            CrudPageSupport.info(this, "Pilih kegiatan sosiometri yang sudah punya pertanyaan.");
            return;
        }
        if (p == null) {
            CrudPageSupport.info(this, "Pilih siswa pemilih terlebih dahulu.");
            return;
        }
        List<Long> dipilih = new ArrayList<>();
        kotak.forEach((id, box) -> {
            if (box.isSelected()) {
                dipilih.add(id);
            }
        });
        if (dipilih.isEmpty()) {
            CrudPageSupport.info(this, "Centang minimal satu teman terlebih dahulu.");
            return;
        }
        if (alasan.getText().isBlank() && !CrudPageSupport.konfirmasi(this,
                "Alasan masih kosong. Tetap simpan? (Alasan bisa diisi nanti lewat tombol "
                + "Ubah alasan.)")) {
            return;
        }
        try {
            SosiometriDao.simpanVote(pertanyaan.id(), p.id(), dipilih, alasan.getText());
            muatVote();
            tampilkanPilihanTersimpan();
            CrudPageSupport.info(this, "Vote " + p.nama() + " tersimpan: "
                    + dipilih.size() + " teman untuk \"" + pertanyaan.kriteria()
                    + "\". Buka menu Diagram Sosiometri untuk melihat hubungannya.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void kosongkanVoteSiswa() {
        KegiatanSosiometri k = (KegiatanSosiometri) kegiatan.getSelectedItem();
        PesertaSosiometri p = (PesertaSosiometri) pemilih.getSelectedItem();
        if (k == null || p == null) {
            CrudPageSupport.info(this, "Pilih kegiatan dan siswa pemilih terlebih dahulu.");
            return;
        }
        if (!CrudPageSupport.konfirmasi(this,
                "Hapus seluruh vote " + p.nama() + " pada kegiatan ini?")) {
            return;
        }
        try {
            SosiometriDao.hapusVoteSiswa(k.id(), p.id());
            kotak.values().forEach(box -> box.setSelected(false));
            muatVote();
            tampilkanPilihanTersimpan();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void hapusVoteTerpilih() {
        int baris = tabelVote.getSelectedRow();
        if (baris < 0 || baris >= barisVote.size()) {
            CrudPageSupport.info(this, "Pilih satu baris vote pada tabel terlebih dahulu.");
            return;
        }
        VoteSosiometri v = barisVote.get(tabelVote.convertRowIndexToModel(baris));
        if (!CrudPageSupport.konfirmasi(this, "Hapus vote " + v.pemilih()
                + " -> " + v.dipilih() + "?")) {
            return;
        }
        try {
            SosiometriDao.hapusVote(v.id());
            muatVote();
            tampilkanPilihanTersimpan();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void ubahAlasanTerpilih() {
        int baris = tabelVote.getSelectedRow();
        if (baris < 0 || baris >= barisVote.size()) {
            CrudPageSupport.info(this, "Pilih satu baris vote pada tabel terlebih dahulu.");
            return;
        }
        VoteSosiometri v = barisVote.get(tabelVote.convertRowIndexToModel(baris));
        Object hasil = javax.swing.JOptionPane.showInputDialog(this,
                v.pemilih() + " -> " + v.dipilih() + " (" + v.kriteria() + ")\n"
                + "Alasan:", "Ubah alasan", javax.swing.JOptionPane.PLAIN_MESSAGE, null, null,
                v.alasan() == null ? "" : v.alasan());
        if (hasil == null) {
            return;
        }
        String teks = hasil.toString().trim();
        if (teks.length() > 300) {
            CrudPageSupport.info(this, "Alasan maksimal 300 karakter.");
            return;
        }
        try {
            SosiometriDao.ubahAlasan(v.id(), teks);
            muatVote();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    // -------------------------------------------------------------------- Page

    @Override
    public String title() {
        return "Vote Sosiometri";
    }

    @Override
    public String subtitle() {
        return "Catat pilihan siswa agar hubungan antar teman muncul di diagram.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muatKegiatan();
        muatKegiatanData();
    }
}
