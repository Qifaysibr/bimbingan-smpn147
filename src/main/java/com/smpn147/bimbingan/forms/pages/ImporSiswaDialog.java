package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.impor.ImporSiswa;
import com.smpn147.bimbingan.impor.ImporSiswa.Baris;
import com.smpn147.bimbingan.impor.ImporSiswa.Pratinjau;
import com.smpn147.bimbingan.impor.ImporSiswa.Status;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.RoundedPanel;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.prefs.Preferences;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Impor data siswa massal dari Excel (.xlsx) atau CSV: unduh template, pilih
 * file, lihat pratinjau per baris, lalu simpan semua baris yang valid sekaligus.
 */
public class ImporSiswaDialog extends JDialog {

    private static final Preferences PREF = Preferences.userNodeForPackage(ImporSiswaDialog.class);
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JLabel infoTahun = Ui.label("", 10.5, Font.PLAIN, Theme.TEXT);
    private final AppButton tombolTahun = FormKit.soft("Atur tahun ajaran aktif", Icons.Type.CALENDAR);
    private final JLabel infoFile = Ui.label("Belum ada file dipilih.", 10.5, Font.PLAIN, Theme.MUTED);
    private final JLabel ringkasan = Ui.label(" ", 10.5, Font.BOLD, Theme.TEXT);
    private final DefaultTableModel model = Ui.model(new String[]{
        "Baris", "NIS", "Nama", "L/P", "Tgl lahir", "Kelas", "Status"});
    private final JTable tabel = Ui.table(model, 28);
    private final AppButton tombolImpor = FormKit.primary("Impor data", Icons.Type.SAVE);

    private Path file;
    private Pratinjau pratinjau;
    private boolean berhasil;

    public ImporSiswaDialog(Window induk) {
        super(induk, "Impor Data Siswa dari Excel", ModalityType.APPLICATION_MODAL);
        setSize(980, 640);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(induk);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(16, 18, 16, 18));
        root.add(bangunLangkah(), BorderLayout.NORTH);
        root.add(bangunTabel(), BorderLayout.CENTER);
        root.add(bangunBawah(), BorderLayout.SOUTH);
        setContentPane(root);

        tombolImpor.setEnabled(false);
        perbaruiTahun();
    }

    /** true bila ada data yang tersimpan (halaman pemanggil perlu memuat ulang). */
    public boolean berhasil() {
        return berhasil;
    }

    // ---------------------------------------------------------------- tampilan

    private JComponent bangunLangkah() {
        RoundedPanel kartu = new RoundedPanel(new BorderLayout(0, 10));
        kartu.setFillColor(Color.WHITE);
        kartu.setBorderColor(Theme.BORDER);
        kartu.setArc(10);
        kartu.setBorder(new EmptyBorder(12, 14, 12, 14));

        AppButton template = FormKit.secondary("1. Unduh template Excel", Icons.Type.DOWNLOAD);
        template.addActionListener(e -> simpanTemplate());
        AppButton pilih = FormKit.primary("2. Pilih file Excel / CSV", Icons.Type.FILE);
        pilih.addActionListener(e -> pilihFile());
        tombolTahun.addActionListener(e -> aturTahun());

        JPanel baris1 = Ui.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        baris1.add(template);
        baris1.add(pilih);
        baris1.add(infoFile);

        JPanel baris2 = Ui.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        baris2.add(Ui.label("Tahun ajaran aktif:", 10.5, Font.BOLD, Theme.SLATE_600));
        baris2.add(infoTahun);
        baris2.add(tombolTahun);

        JLabel petunjuk = Ui.label("<html>Kolom wajib: <b>NIS, Nama Siswa, L/P</b>. Kolom lain: NISN, "
                + "Tempat Lahir, Tanggal Lahir, Alamat, No. Telepon Wali, Kelas. Judul kolom dari "
                + "Dapodik (NIPD, JK, HP, Rombel) juga dikenali. Siswa dengan NIS yang sudah ada "
                + "akan diperbarui; kelas yang belum ada dibuat otomatis.</html>",
                9.5, Font.PLAIN, Theme.MUTED);

        JPanel isi = Ui.vbox();
        baris1.setAlignmentX(Component.LEFT_ALIGNMENT);
        baris2.setAlignmentX(Component.LEFT_ALIGNMENT);
        petunjuk.setAlignmentX(Component.LEFT_ALIGNMENT);
        isi.add(baris1);
        isi.add(javax.swing.Box.createVerticalStrut(8));
        isi.add(baris2);
        isi.add(javax.swing.Box.createVerticalStrut(8));
        isi.add(petunjuk);
        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    private JComponent bangunTabel() {
        int[] lebar = {50, 90, 200, 40, 90, 70, 380};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        tabel.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean pilih,
                    boolean fokus, int r, int c) {
                Component k = super.getTableCellRendererComponent(t, v, pilih, fokus, r, c);
                String s = String.valueOf(v);
                if (!pilih) {
                    k.setForeground(s.startsWith("Galat") ? Theme.DANGER_DARK
                            : s.startsWith("Perbarui") ? Theme.WARNING_DARK : Theme.SUCCESS_DARK);
                }
                setToolTipText(s);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return k;
            }
        });
        JPanel isi = Ui.panel(new BorderLayout(0, 8));
        isi.add(ringkasan, BorderLayout.NORTH);
        isi.add(Ui.roundedTable(tabel), BorderLayout.CENTER);
        return FormKit.card("3. Pratinjau", Icons.Type.TABLE,
                "Periksa sebelum menyimpan. Baris bertanda Galat dilewati.", isi);
    }

    private JComponent bangunBawah() {
        tombolImpor.addActionListener(e -> impor());
        AppButton tutup = FormKit.soft("Tutup", null);
        tutup.addActionListener(e -> dispose());
        JPanel p = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.add(tutup);
        p.add(tombolImpor);
        return p;
    }

    // ------------------------------------------------------------------- aksi

    private void perbaruiTahun() {
        try {
            var ta = ReferensiDao.tahunAjaranAktif();
            if (ta == null) {
                infoTahun.setText("belum ada - kolom Kelas tidak bisa diproses");
                infoTahun.setForeground(Theme.DANGER_DARK);
                tombolTahun.setText("Buat tahun ajaran aktif");
            } else {
                infoTahun.setText(ta.toString());
                infoTahun.setForeground(Theme.TEXT);
                tombolTahun.setText("Ganti tahun ajaran aktif");
            }
        } catch (RuntimeException e) {
            CrudPageSupport.galat(getRootPane(), e);
        }
    }

    private void aturTahun() {
        if (aturTahunAjaran(this)) {
            berhasil = true;
            perbaruiTahun();
            if (file != null) {
                periksa();
            }
        }
    }

    /**
     * Dialog membuat / mengaktifkan tahun ajaran (dipakai juga oleh halaman Kelas).
     * Mengembalikan true bila tahun ajaran aktif berubah.
     */
    static boolean aturTahunAjaran(Component induk) {
        LocalDate kini = LocalDate.now();
        int awal = kini.getMonthValue() >= 7 ? kini.getYear() : kini.getYear() - 1;
        JSpinner tahun = new JSpinner(new SpinnerNumberModel(awal, 2000, 2100, 1));
        tahun.setEditor(new JSpinner.NumberEditor(tahun, "#"));
        JComboBox<String> semester = FormKit.combo("GANJIL", "GENAP");
        semester.setSelectedIndex(kini.getMonthValue() >= 7 ? 0 : 1);
        FormKit.FormGrid grid = new FormKit.FormGrid(2);
        grid.add("Tahun mulai (mis. 2026 untuk 2026/2027)", tahun);
        grid.add("Semester", semester);
        grid.setPreferredSize(new Dimension(Theme.scaled(420), grid.getPreferredSize().height));
        if (javax.swing.JOptionPane.showConfirmDialog(induk, grid, "Tahun ajaran aktif",
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE)
                != javax.swing.JOptionPane.OK_OPTION) {
            return false;
        }
        try {
            int mulai = (Integer) tahun.getValue();
            ReferensiDao.aktifkanTahunAjaran(mulai, (String) semester.getSelectedItem());
            javax.swing.JOptionPane.showMessageDialog(induk, "Tahun ajaran aktif sekarang "
                    + mulai + "/" + (mulai + 1) + " " + semester.getSelectedItem() + ".",
                    "Informasi", javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return true;
        } catch (RuntimeException e) {
            javax.swing.JOptionPane.showMessageDialog(induk, e.getMessage(), "Kesalahan",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void simpanTemplate() {
        JFileChooser pilih = pemilih();
        pilih.setDialogTitle("Simpan template Excel");
        pilih.setFileFilter(new FileNameExtensionFilter("Excel (.xlsx)", "xlsx"));
        pilih.setSelectedFile(new File(pilih.getCurrentDirectory(), "Template impor siswa.xlsx"));
        if (pilih.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = pilih.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".xlsx")) {
            f = new File(f.getParentFile(), f.getName() + ".xlsx");
        }
        if (f.exists() && !CrudPageSupport.konfirmasi(getRootPane(), f.getName() + " sudah ada. Timpa?")) {
            return;
        }
        try {
            ImporSiswa.tulisTemplate(f.toPath());
            ingatFolder(f);
            if (CrudPageSupport.konfirmasi(getRootPane(), "Template tersimpan:\n" + f.getAbsolutePath()
                    + "\n\nIsi lembar \"Data Siswa\", simpan, lalu klik \"2. Pilih file\".\n"
                    + "Buka template sekarang?")) {
                java.awt.Desktop.getDesktop().open(f);
            }
        } catch (Exception e) {
            CrudPageSupport.galat(getRootPane(), e);
        }
    }

    private void pilihFile() {
        JFileChooser pilih = pemilih();
        pilih.setDialogTitle("Pilih file data siswa");
        pilih.setFileFilter(new FileNameExtensionFilter("Excel / CSV (.xlsx, .csv)", "xlsx", "csv"));
        if (pilih.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        file = pilih.getSelectedFile().toPath();
        ingatFolder(pilih.getSelectedFile());
        infoFile.setText(file.getFileName().toString());
        infoFile.setForeground(Theme.TEXT);
        periksa();
    }

    /** Baca & periksa file di latar belakang, lalu tampilkan pratinjau. */
    private void periksa() {
        tombolImpor.setEnabled(false);
        model.setRowCount(0);
        ringkasan.setText("Memeriksa file...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Pratinjau, Void>() {
            @Override
            protected Pratinjau doInBackground() throws Exception {
                Pratinjau p = ImporSiswa.periksa(file);
                ImporSiswa.cocokkanDatabase(p);
                return p;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    pratinjau = get();
                    tampilkan();
                } catch (java.util.concurrent.ExecutionException e) {
                    pratinjau = null;
                    ringkasan.setText(" ");
                    Throwable sebab = e.getCause() == null ? e : e.getCause();
                    CrudPageSupport.galat(getRootPane(), sebab instanceof Exception ex ? ex
                            : new Exception(sebab.getMessage()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void tampilkan() {
        model.setRowCount(0);
        for (Baris b : pratinjau.baris) {
            model.addRow(new Object[]{b.nomorBaris, nilai(b.nis), nilai(b.nama), nilai(b.jk),
                b.tanggal == null ? "" : TANGGAL.format(b.tanggal), nilai(b.kelas), b.keterangan()});
        }
        long baru = pratinjau.jumlah(Status.BARU);
        long ubah = pratinjau.jumlah(Status.PERBARUI);
        long galat = pratinjau.jumlah(Status.GALAT);
        String teks = pratinjau.baris.size() + " baris: " + baru + " baru, " + ubah
                + " diperbarui, " + galat + " galat (dilewati).";
        if (!pratinjau.kelasBaru.isEmpty()) {
            teks += "  Kelas baru: " + String.join(", ", pratinjau.kelasBaru) + ".";
        }
        ringkasan.setText(teks);
        ringkasan.setForeground(galat > 0 ? Theme.WARNING_DARK : Theme.TEXT);
        long valid = baru + ubah;
        tombolImpor.setText(valid == 0 ? "Impor data" : "Impor " + valid + " data");
        tombolImpor.setEnabled(valid > 0);
    }

    private void impor() {
        if (pratinjau == null) {
            return;
        }
        long galat = pratinjau.jumlah(Status.GALAT);
        long valid = pratinjau.baris.size() - galat;
        String pesan = "Simpan " + valid + " data siswa ke database?"
                + (galat > 0 ? "\n" + galat + " baris bergalat akan dilewati." : "")
                + (pratinjau.kelasBaru.isEmpty() ? ""
                    : "\nKelas baru yang dibuat: " + String.join(", ", pratinjau.kelasBaru) + ".");
        if (!CrudPageSupport.konfirmasi(getRootPane(), pesan)) {
            return;
        }
        tombolImpor.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<ImporSiswa.Hasil, Void>() {
            @Override
            protected ImporSiswa.Hasil doInBackground() {
                return ImporSiswa.simpan(pratinjau);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    ImporSiswa.Hasil h = get();
                    berhasil = true;
                    CrudPageSupport.info(getRootPane(), "Impor selesai.\n"
                            + "- Siswa baru: " + h.baru() + "\n"
                            + "- Siswa diperbarui: " + h.diperbarui() + "\n"
                            + "- Kelas baru dibuat: " + h.kelasDibuat() + "\n"
                            + "- Penempatan kelas diubah: " + h.penempatan());
                    periksa();          // segarkan pratinjau (semua kini "Perbarui")
                } catch (java.util.concurrent.ExecutionException e) {
                    tombolImpor.setEnabled(true);
                    Throwable sebab = e.getCause() == null ? e : e.getCause();
                    CrudPageSupport.galat(getRootPane(), new Exception("Impor dibatalkan, tidak ada "
                            + "data yang tersimpan.\n" + sebab.getMessage()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    // ---------------------------------------------------------------- bantuan

    private JFileChooser pemilih() {
        String folder = PREF.get("folder", System.getProperty("user.home"));
        return new JFileChooser(folder);
    }

    private void ingatFolder(File f) {
        if (f.getParentFile() != null) {
            PREF.put("folder", f.getParentFile().getAbsolutePath());
        }
    }

    private static String nilai(String s) {
        return s == null ? "" : s;
    }
}
