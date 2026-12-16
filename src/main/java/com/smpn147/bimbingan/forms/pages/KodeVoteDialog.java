package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import com.smpn147.bimbingan.model.Models.KodeVote;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.RoundedPanel;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.geom.RoundRectangle2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Kode vote web: guru BK membuat kode pribadi untuk tiap siswa, mencetak kartu
 * kode, lalu siswa mengisi angket sosiometri sendiri lewat web. Vote yang masuk
 * langsung tersimpan di tabel yang sama dengan halaman Vote Sosiometri.
 */
public class KodeVoteDialog extends JDialog {

    private static final Preferences PREF =
            Preferences.userNodeForPackage(KodeVoteDialog.class);
    private static final String KUNCI_URL = "voteWebUrl";

    private final KegiatanSosiometri kegiatan;
    private final JTextField alamatWeb = FormKit.field(PREF.get(KUNCI_URL, ""));
    private final DefaultTableModel model = Ui.model(
            new String[]{"Nama siswa", "NIS", "Kode vote", "Status", "Terakhir dibuka"});
    private final JTable tabel = Ui.table(model, 30);
    private final JLabel ringkasan = Ui.label("", 10.5, Font.BOLD, Theme.TEXT);
    private final List<KodeVote> data = new ArrayList<>();

    public KodeVoteDialog(Window induk, KegiatanSosiometri kegiatan) {
        super(induk, "Kode Vote Web - " + kegiatan.nama(), ModalityType.APPLICATION_MODAL);
        this.kegiatan = kegiatan;
        setSize(860, 620);
        setMinimumSize(new Dimension(740, 500));
        setLocationRelativeTo(induk);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(16, 18, 16, 18));
        root.add(bangunAtas(), BorderLayout.NORTH);
        root.add(bangunTabel(), BorderLayout.CENTER);
        root.add(bangunAksi(), BorderLayout.SOUTH);
        setContentPane(root);

        alamatWeb.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { simpanUrl(); }
            @Override public void removeUpdate(DocumentEvent e) { simpanUrl(); }
            @Override public void changedUpdate(DocumentEvent e) { simpanUrl(); }
        });
        muat();
    }

    private JComponent bangunAtas() {
        RoundedPanel kartu = new RoundedPanel(new BorderLayout(0, 8));
        kartu.setFillColor(Color.WHITE);
        kartu.setBorderColor(Theme.BORDER);
        kartu.setArc(10);
        kartu.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel teks = Ui.vbox();
        teks.add(Ui.label(kegiatan.nama() + "  -  Kelas " + kegiatan.kelas(), 13, Font.BOLD,
                Theme.TEXT));
        boolean buka = "BERLANGSUNG".equals(kegiatan.status());
        JLabel status = Ui.label(buka
                ? "Status BERLANGSUNG: siswa sudah bisa mengisi lewat web."
                : "Status " + kegiatan.status() + ": web vote masih tertutup. Ubah status "
                  + "kegiatan menjadi BERLANGSUNG saat siswa mulai mengisi.",
                10, Font.PLAIN, buka ? Theme.SUCCESS_DARK : Theme.WARNING_DARK);
        status.setBorder(new EmptyBorder(3, 0, 0, 0));
        teks.add(status);
        ringkasan.setBorder(new EmptyBorder(4, 0, 0, 0));
        teks.add(ringkasan);
        kartu.add(teks, BorderLayout.NORTH);

        JPanel baris = Ui.panel(new BorderLayout(8, 0));
        baris.add(Ui.label("Alamat web vote", 10, Font.BOLD, Theme.SLATE_600), BorderLayout.WEST);
        alamatWeb.setToolTipText("Contoh: https://vote-bk-smpn147.vercel.app");
        baris.add(alamatWeb, BorderLayout.CENTER);
        AppButton salin = FormKit.soft("Salin", Icons.Type.CLIPBOARD);
        salin.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(alamatWeb.getText().trim()), null);
        });
        baris.add(salin, BorderLayout.EAST);
        kartu.add(baris, BorderLayout.SOUTH);
        return kartu;
    }

    private JComponent bangunTabel() {
        tabel.getColumnModel().getColumn(2).setCellRenderer(
                Ui.textRenderer(SwingConstants.CENTER, true));
        tabel.getColumnModel().getColumn(3).setCellRenderer(
                Ui.textRenderer(SwingConstants.CENTER, false));
        return Ui.roundedTable(tabel);
    }

    private JComponent bangunAksi() {
        AppButton buat = FormKit.primary("Buat kode siswa", Icons.Type.PLUS);
        buat.addActionListener(e -> buatKode());
        AppButton pdf = FormKit.secondary("Simpan PDF", Icons.Type.DOWNLOAD);
        pdf.setToolTipText("Simpan kartu kode sebagai PDF A4 (10 kartu per halaman)");
        pdf.addActionListener(e -> simpanPdf());
        AppButton cetak = FormKit.soft("Cetak", Icons.Type.PRINTER);
        cetak.setToolTipText("Kirim langsung ke printer");
        cetak.addActionListener(e -> cetak());
        AppButton ganti = FormKit.soft("Ganti kode terpilih", Icons.Type.ROTATE);
        ganti.addActionListener(e -> gantiKode());
        AppButton muatUlang = FormKit.soft("Muat ulang", Icons.Type.REFRESH);
        muatUlang.addActionListener(e -> muat());
        AppButton tutup = FormKit.soft("Tutup", Icons.Type.CHECK);
        tutup.addActionListener(e -> dispose());

        JPanel aksi = Ui.panel(new BorderLayout());
        JPanel kiri = Ui.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        kiri.add(buat);
        kiri.add(pdf);
        kiri.add(cetak);
        kiri.add(ganti);
        kiri.add(muatUlang);
        aksi.add(kiri, BorderLayout.WEST);
        JPanel kanan = Ui.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        kanan.add(tutup);
        aksi.add(kanan, BorderLayout.EAST);

        JPanel bawah = Ui.vbox();
        bawah.add(aksi);
        JLabel catatan = Ui.label("Kode bersifat rahasia. Cetak lalu bagikan satu kartu ke "
                + "tiap siswa. Untuk mengizinkan siswa mengisi ulang, hapus vote-nya di halaman "
                + "Vote Sosiometri.", 9.5, Font.PLAIN, Theme.MUTED);
        catatan.setBorder(new EmptyBorder(8, 2, 0, 0));
        bawah.add(catatan);
        return bawah;
    }

    private void muat() {
        try {
            data.clear();
            data.addAll(SosiometriDao.kodeVote(kegiatan.id()));
            model.setRowCount(0);
            int sudah = 0;
            for (KodeVote k : data) {
                if (k.sudahVote()) {
                    sudah++;
                }
                model.addRow(new Object[]{k.nama(), k.nis(), k.kodeTampil(),
                    k.sudahVote() ? "Sudah mengisi" : "Belum", k.terakhirDibuka()});
            }
            ringkasan.setText(data.isEmpty()
                    ? "Belum ada kode. Klik \"Buat kode siswa\"."
                    : sudah + " dari " + data.size() + " siswa sudah mengisi.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(getRootPane(), e);
        }
    }

    private void buatKode() {
        try {
            int baru = SosiometriDao.buatKodeVote(kegiatan.id());
            muat();
            CrudPageSupport.info(getRootPane(), baru == 0
                    ? "Semua siswa aktif di kelas ini sudah punya kode."
                    : baru + " kode vote baru dibuat.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(getRootPane(), e);
        }
    }

    private void gantiKode() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            CrudPageSupport.info(getRootPane(), "Pilih siswa pada tabel terlebih dahulu.");
            return;
        }
        KodeVote k = data.get(tabel.convertRowIndexToModel(baris));
        if (!CrudPageSupport.konfirmasi(getRootPane(), "Ganti kode vote " + k.nama()
                + "? Kode lama langsung tidak berlaku.")) {
            return;
        }
        try {
            SosiometriDao.gantiKodeVote(kegiatan.id(), k.idSiswa());
            muat();
        } catch (RuntimeException e) {
            CrudPageSupport.galat(getRootPane(), e);
        }
    }

    private void simpanUrl() {
        PREF.put(KUNCI_URL, alamatWeb.getText().trim());
    }

    /**
     * Kartu yang akan dicetak: baris terpilih saja, atau semua siswa yang belum
     * mengisi bila tidak ada baris yang dipilih. {@code null} bila batal.
     */
    private KartuPrintable siapkanKartu() {
        List<KodeVote> kartu = new ArrayList<>();
        int[] terpilih = tabel.getSelectedRows();
        if (terpilih.length > 0) {
            for (int b : terpilih) {
                kartu.add(data.get(tabel.convertRowIndexToModel(b)));
            }
        } else {
            for (KodeVote k : data) {
                if (!k.sudahVote()) {
                    kartu.add(k);
                }
            }
        }
        if (kartu.isEmpty()) {
            CrudPageSupport.info(getRootPane(), data.isEmpty()
                    ? "Buat kode siswa terlebih dahulu."
                    : "Semua siswa sudah mengisi. Pilih baris tertentu bila tetap ingin mencetak.");
            return null;
        }
        if (alamatWeb.getText().isBlank() && !CrudPageSupport.konfirmasi(getRootPane(),
                "Alamat web vote masih kosong, jadi QR dan alamat web tidak tercetak di kartu. Tetap lanjut?")) {
            return null;
        }
        return new KartuPrintable(kartu, kegiatan, alamatWeb.getText().trim());
    }

    /** Simpan kartu kode langsung sebagai PDF (tidak butuh printer). */
    private void simpanPdf() {
        KartuPrintable isi = siapkanKartu();
        if (isi == null) {
            return;
        }
        javax.swing.JFileChooser pilih = new javax.swing.JFileChooser();
        pilih.setDialogTitle("Simpan kartu kode sebagai PDF");
        pilih.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PDF", "pdf"));
        String nama = ("Kartu kode vote - " + kegiatan.nama())
                .replaceAll("[^\\p{L}\\p{N} ._-]", "").trim();
        pilih.setSelectedFile(new java.io.File(nama + ".pdf"));
        if (pilih.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.io.File berkas = pilih.getSelectedFile();
        if (!berkas.getName().toLowerCase().endsWith(".pdf")) {
            berkas = new java.io.File(berkas.getParentFile(), berkas.getName() + ".pdf");
        }
        if (berkas.exists() && !CrudPageSupport.konfirmasi(getRootPane(),
                berkas.getName() + " sudah ada. Timpa?")) {
            return;
        }
        try {
            com.smpn147.bimbingan.ui.PdfGambar.simpan(isi, berkas.toPath());
        } catch (java.io.IOException e) {
            CrudPageSupport.galat(getRootPane(), e);
            return;
        }
        if (CrudPageSupport.konfirmasi(getRootPane(), "PDF tersimpan:\n" + berkas.getAbsolutePath()
                + "\n\nBuka sekarang?")) {
            try {
                java.awt.Desktop.getDesktop().open(berkas);
            } catch (Exception e) {
                CrudPageSupport.info(getRootPane(), "PDF tersimpan, tetapi tidak bisa dibuka "
                        + "otomatis. Buka manual dari folder tersebut.");
            }
        }
    }

    /** Kirim kartu kode langsung ke printer. */
    private void cetak() {
        KartuPrintable isi = siapkanKartu();
        if (isi == null) {
            return;
        }
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Kartu kode vote - " + kegiatan.nama());
        job.setPrintable(isi, job.validatePage(com.smpn147.bimbingan.ui.PdfGambar.a4()));
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException e) {
                CrudPageSupport.galat(getRootPane(), e);
            }
        }
    }

    /**
     * Isi QR: alamat web + kode siswa, misalnya https://contoh.vercel.app/?k=ABCD-EF23.
     * Web vote mengisi kode otomatis lalu menghapusnya dari riwayat browser.
     * {@code null} bila alamat web kosong.
     */
    static String tautanQr(String alamat, String kode) {
        String a = alamat == null ? "" : alamat.trim();
        if (a.isEmpty()) {
            return null;
        }
        if (!a.matches("(?i)^https?://.*")) {
            a = "https://" + a;
        }
        if (!a.contains("?")) {
            if (!a.matches("(?i)^https?://[^/]+/.*")) {
                a = a + "/";
            }
            return a + "?k=" + kode;
        }
        return a + "&k=" + kode;
    }

    /** Menggambar kartu kode 2 kolom x 5 baris per halaman, dengan garis potong. */
    static final class KartuPrintable implements Printable {

        private static final int KOLOM = 2;
        private static final int BARIS = 5;

        private final List<KodeVote> kartu;
        private final KegiatanSosiometri kegiatan;
        private final String url;

        KartuPrintable(List<KodeVote> kartu, KegiatanSosiometri kegiatan, String url) {
            this.kartu = kartu;
            this.kegiatan = kegiatan;
            this.url = url;
        }

        @Override
        public int print(Graphics g, PageFormat pf, int halaman) {
            int perHalaman = KOLOM * BARIS;
            if (halaman * perHalaman >= kartu.size()) {
                return NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            double x0 = pf.getImageableX();
            double y0 = pf.getImageableY();
            double lebar = pf.getImageableWidth() / KOLOM;
            double tinggi = pf.getImageableHeight() / BARIS;

            for (int i = 0; i < perHalaman; i++) {
                int idx = halaman * perHalaman + i;
                if (idx >= kartu.size()) {
                    break;
                }
                double x = x0 + (i % KOLOM) * lebar;
                double y = y0 + (i / KOLOM) * tinggi;
                gambarKartu(g2, kartu.get(idx), x + 6, y + 6, lebar - 12, tinggi - 12);
            }
            return PAGE_EXISTS;
        }

        private void gambarKartu(Graphics2D g, KodeVote k, double x, double y, double w, double h) {
            g.setColor(new Color(0x94A3B8));
            g.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[]{4f, 3f}, 0f));
            g.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10));

            // QR di kanan atas (hanya bila alamat web diisi)
            String tautan = tautanQr(url, k.kodeTampil());
            double sisiQr = tautan == null ? 0 : Math.min(h - 46, 88);
            if (tautan != null) {
                gambarQr(g, tautan, x + w - 10 - sisiQr, y + 8, sisiQr);
            }

            int px = (int) x + 12;
            int lebarKolom = (int) (w - 24 - (sisiQr > 0 ? sisiQr + 6 : 0));
            int lebarPenuh = (int) w - 24;
            int py = (int) y + 18;

            g.setColor(new Color(0x1D4ED8));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 7));
            g.drawString(potong(g, "SOSIOMETRI  -  BK SMPN 147", lebarKolom), px, py);

            g.setColor(new Color(0x1E293B));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            py += 15;
            g.drawString(potong(g, k.nama(), lebarKolom), px, py);

            g.setColor(new Color(0x475569));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 7));
            py += 11;
            g.drawString(potong(g, kegiatan.nama() + "  -  Kelas " + kegiatan.kelas(), lebarKolom),
                    px, py);

            py += 14;
            g.drawString("Kode vote:", px, py);
            g.setColor(Color.BLACK);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
            FontMetrics fm = g.getFontMetrics();
            py += fm.getAscent();
            g.drawString(k.kodeTampil(), px, py);

            // Baris bawah selebar kartu
            int bawah = (int) (y + h) - 10;
            g.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 6));
            g.setColor(new Color(0x475569));
            g.drawString("Rahasia - jangan tunjukkan kartu ini ke teman.", px, bawah);
            if (!url.isEmpty()) {
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 7));
                g.drawString(potong(g, "Scan QR, atau buka " + url, lebarPenuh), px, bawah - 10);
            }
        }

        /** Gambar QR sebagai kotak-kotak vektor (tajam di printer maupun PDF). */
        private static void gambarQr(Graphics2D g, String teks, double x, double y, double sisi) {
            io.nayuki.qrcodegen.QrCode qr;
            try {
                qr = io.nayuki.qrcodegen.QrCode.encodeText(teks, io.nayuki.qrcodegen.QrCode.Ecc.MEDIUM);
            } catch (io.nayuki.qrcodegen.DataTooLongException e) {
                return;     // alamat terlalu panjang untuk QR: kartu tetap memuat kode
            }
            int tepi = 2;   // zona sepi (quiet zone) dalam satuan modul
            double modul = sisi / (qr.size + 2 * tepi);
            g.setColor(Color.WHITE);
            g.fill(new java.awt.geom.Rectangle2D.Double(x, y, sisi, sisi));
            g.setColor(Color.BLACK);
            for (int r = 0; r < qr.size; r++) {
                for (int c = 0; c < qr.size; c++) {
                    if (qr.getModule(c, r)) {
                        g.fill(new java.awt.geom.Rectangle2D.Double(
                                x + (c + tepi) * modul, y + (r + tepi) * modul,
                                modul + 0.02, modul + 0.02));
                    }
                }
            }
        }

        private static String potong(Graphics2D g, String teks, int maks) {
            FontMetrics fm = g.getFontMetrics();
            if (fm.stringWidth(teks) <= maks) {
                return teks;
            }
            String s = teks;
            while (s.length() > 1 && fm.stringWidth(s + "...") > maks) {
                s = s.substring(0, s.length() - 1);
            }
            return s + "...";
        }
    }
}
