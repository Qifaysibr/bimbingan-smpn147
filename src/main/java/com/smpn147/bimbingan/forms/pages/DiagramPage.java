package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.HasilSosiometri;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.GraphPanel;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/** Halaman Diagram Sosiometri: visualisasi hubungan sosial antar siswa. */
public class DiagramPage extends JPanel implements Page {

    private final JComboBox<KegiatanSosiometri> kegiatan =
            FormKit.combo(new ArrayList<KegiatanSosiometri>());
    private final GraphPanel grafik = new GraphPanel();
    private final DefaultTableModel model = Ui.model(
            new String[]{"Siswa", "NIS", "Kelas", "Kriteria", "Dipilih sebanyak"});
    private final JTable tabel = Ui.table(model, 30);
    private final JLabel keterangan = Ui.label("Pilih kegiatan sosiometri untuk melihat diagram.",
            10, Font.PLAIN, Theme.MUTED);

    public DiagramPage() {
        setLayout(new BorderLayout(0, 12));
        setOpaque(true);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(bangunKontrol(), BorderLayout.NORTH);

        JPanel tengah = FormKit.card("Diagram Hubungan Sosial", Icons.Type.NETWORK,
                "Panah menunjukkan pilihan siswa; hijau berarti timbal balik", grafik);
        grafik.setPreferredSize(new Dimension(700, 300));
        grafik.setMinimumSize(new Dimension(400, 240));

        tabel.setMinimumSize(new Dimension(400, 90));
        JPanel bawah = FormKit.card("Rekap Pilihan", Icons.Type.TABLE,
                "Jumlah dipilih oleh teman sekelas", tabel);

        javax.swing.JSplitPane split = new javax.swing.JSplitPane(
                javax.swing.JSplitPane.VERTICAL_SPLIT, tengah, bawah);
        split.setResizeWeight(0.58);
        split.setBorder(null);
        split.setOpaque(false);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);
    }

    private JComponent bangunKontrol() {
        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        kiri.setOpaque(false);
        kiri.add(Ui.label("Kegiatan", 10, Font.BOLD, Theme.SLATE_600));
        kegiatan.setPreferredSize(new Dimension(300, 32));
        kegiatan.addActionListener(e -> muatDiagram());
        kiri.add(kegiatan);

        AppButton cetak = FormKit.secondary("Cetak", Icons.Type.PRINTER);
        cetak.addActionListener(e -> cetak());
        AppButton ekspor = FormKit.secondary("Ekspor gambar", Icons.Type.IMAGE);
        ekspor.addActionListener(e -> ekspor());
        AppButton perbesar = FormKit.soft("Perbesar", Icons.Type.PLUS);
        perbesar.addActionListener(e -> grafik.setZoom(grafik.getZoom() + 0.15));
        AppButton perkecil = FormKit.soft("Perkecil", Icons.Type.MINUS);
        perkecil.addActionListener(e -> grafik.setZoom(grafik.getZoom() - 0.15));

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        kanan.setOpaque(false);
        kanan.add(perbesar);
        kanan.add(perkecil);
        kanan.add(cetak);
        kanan.add(ekspor);

        baris.add(kiri, BorderLayout.WEST);
        baris.add(kanan, BorderLayout.EAST);

        JPanel pembungkus = Ui.panel(new BorderLayout(0, 6));
        pembungkus.add(baris, BorderLayout.NORTH);
        pembungkus.add(keterangan, BorderLayout.SOUTH);
        return pembungkus;
    }

    private void muatKegiatan() {
        List<KegiatanSosiometri> daftar = SosiometriDao.semua();
        KegiatanSosiometri dipilih = (KegiatanSosiometri) kegiatan.getSelectedItem();
        kegiatan.removeAllItems();
        for (KegiatanSosiometri k : daftar) {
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
    }

    private void muatDiagram() {
        KegiatanSosiometri k = (KegiatanSosiometri) kegiatan.getSelectedItem();
        model.setRowCount(0);
        if (k == null) {
            grafik.setData(List.of(), List.of());
            keterangan.setText("Belum ada kegiatan sosiometri. Tambahkan melalui menu Sosiometri.");
            return;
        }
        try {
            List<String> peserta = SosiometriDao.pesertaKegiatan(k.id());
            List<Object[]> pilihan = SosiometriDao.pilihan(k.id());
            grafik.setTitle(k.nama() + " - " + k.kelas());
            grafik.setData(peserta, pilihan);

            List<HasilSosiometri> hasil = SosiometriDao.hasil(k.id());
            for (HasilSosiometri h : hasil) {
                model.addRow(new Object[]{h.nama(), h.nis(), h.kelas(), h.kriteria(),
                    h.jumlahDipilih() + " kali"});
            }
            keterangan.setText(peserta.size() + " siswa peserta, " + pilihan.size()
                    + " pasangan pilihan tercatat.");
        } catch (RuntimeException e) {
            CrudPageSupport.galat(this, e);
        }
    }

    private void cetak() {
        try {
            BufferedImage gambar = grafik.renderImage(2.0);
            java.awt.print.PrinterJob job = java.awt.print.PrinterJob.getPrinterJob();
            job.setPrintable((g, format, pageIndex) -> {
                if (pageIndex > 0) {
                    return java.awt.print.Printable.NO_SUCH_PAGE;
                }
                Graphics2D g2 = (Graphics2D) g;
                double skala = Math.min(format.getImageableWidth() / gambar.getWidth(),
                        format.getImageableHeight() / gambar.getHeight());
                g2.translate(format.getImageableX(), format.getImageableY());
                int lebar = (int) Math.round(gambar.getWidth() * skala);
                int tinggi = (int) Math.round(gambar.getHeight() * skala);
                g2.drawImage(gambar, 0, 0, lebar, tinggi, null);
                return java.awt.print.Printable.PAGE_EXISTS;
            });
            if (job.printDialog()) {
                job.print();
            }
        } catch (Exception e) {
            CrudPageSupport.galat(this, e instanceof RuntimeException re ? re
                    : new RuntimeException("Gagal mencetak diagram: " + e.getMessage(), e));
        }
    }

    private void ekspor() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan diagram sebagai gambar");
        chooser.setSelectedFile(new File("diagram-sosiometri.png"));
        chooser.setFileFilter(new FileNameExtensionFilter("Gambar PNG", "png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".png")) {
                file = new File(file.getParentFile(), file.getName() + ".png");
            }
            BufferedImage gambar = grafik.renderImage(2.0);
            ImageIO.write(gambar, "png", file);
            CrudPageSupport.info(this, "Diagram disimpan di " + file.getAbsolutePath());
        } catch (Exception e) {
            CrudPageSupport.galat(this, e instanceof RuntimeException re ? re
                    : new RuntimeException("Gagal menyimpan gambar: " + e.getMessage(), e));
        }
    }

    @Override
    public String title() {
        return "Diagram Sosiometri";
    }

    @Override
    public String subtitle() {
        return "Visualisasi hubungan sosial antarsiswa berdasarkan hasil angket.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        muatKegiatan();
        muatDiagram();
    }
}
