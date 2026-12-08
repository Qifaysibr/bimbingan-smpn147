package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.dao.DashboardDao;
import com.smpn147.bimbingan.dao.DashboardDao.Statistik;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.RoundedPanel;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Ringkasan aplikasi: statistik, catatan terbaru, dan siswa yang perlu perhatian. */
public class DashboardPage extends JPanel implements Page {

    private static final DateTimeFormatter TANGGAL =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id-ID"));

    private final JLabel sapaan = Ui.label("", 15, Font.BOLD, Theme.TEXT);
    private final JPanel barisStatistik = Ui.panel(new GridLayout(1, 0, 12, 0));
    private final DefaultTableModel modelCatatan =
            Ui.model(new String[]{"Tanggal", "Siswa", "Status", "Deskripsi"});
    private final DefaultTableModel modelKelas =
            Ui.model(new String[]{"Kelas", "Jumlah siswa"});
    private final DefaultTableModel modelPerhatian =
            Ui.model(new String[]{"Siswa", "Catatan pemantauan"});

    public DashboardPage() {
        setLayout(new BorderLayout(0, 14));
        setOpaque(true);
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        add(bangunKepala(), BorderLayout.NORTH);
        add(bangunIsi(), BorderLayout.CENTER);
    }

    private JComponent bangunKepala() {
        JPanel panel = Ui.panel(new BorderLayout(0, 12));
        JPanel teks = Ui.panel(null);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        sapaan.setAlignmentX(LEFT_ALIGNMENT);
        JLabel keterangan = Ui.label("Berikut ringkasan data bimbingan siswa hari ini.",
                11, Font.PLAIN, Theme.MUTED);
        keterangan.setAlignmentX(LEFT_ALIGNMENT);
        keterangan.setBorder(new EmptyBorder(3, 0, 0, 0));
        teks.add(sapaan);
        teks.add(keterangan);

        panel.add(teks, BorderLayout.NORTH);
        panel.add(barisStatistik, BorderLayout.CENTER);
        return panel;
    }

    private JComponent bangunIsi() {
        JPanel grid = Ui.panel(new GridLayout(1, 3, 14, 0));

        JTable tabelCatatan = Ui.table(modelCatatan, 30);
        tandaiKolomPertama(tabelCatatan);
        grid.add(FormKit.card("Catatan perilaku terbaru", Icons.Type.ACTIVITY,
                "5 catatan terakhir", tabel(tabelCatatan)));

        JTable tabelKelas = Ui.table(modelKelas, 30);
        grid.add(FormKit.card("Siswa per kelas", Icons.Type.LAYERS,
                "Tahun ajaran berjalan", tabel(tabelKelas)));

        JTable tabelPerhatian = Ui.table(modelPerhatian, 30);
        grid.add(FormKit.card("Perlu perhatian", Icons.Type.USER_CHECK,
                "Pemantauan terbanyak", tabel(tabelPerhatian)));

        return grid;
    }

    private JComponent tabel(JTable tabel) {
        RoundedPanel bungkus = new RoundedPanel(new BorderLayout());
        bungkus.setFillColor(Color.WHITE);
        bungkus.setBorderColor(Theme.BORDER);
        bungkus.setArc(8);
        bungkus.setBorder(new EmptyBorder(1, 1, 1, 1));
        JScrollPane scroll = Ui.scroll(tabel);
        scroll.getViewport().setBackground(Color.WHITE);
        bungkus.add(scroll, BorderLayout.CENTER);
        bungkus.setPreferredSize(new Dimension(240, 260));
        return bungkus;
    }

    private void tandaiKolomPertama(JTable tabel) {
        tabel.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected,
                        focus, row, column);
                label.setBorder(new EmptyBorder(0, 10, 0, 10));
                label.setHorizontalAlignment(SwingConstants.LEFT);
                return label;
            }
        });
    }

    @Override
    public String title() {
        return "Dashboard";
    }

    @Override
    public String subtitle() {
        return "Ringkasan aktivitas bimbingan dan perilaku siswa SMPN 147.";
    }

    @Override
    public JComponent view() {
        return this;
    }

    @Override
    public void refresh() {
        String nama = com.smpn147.bimbingan.auth.Session.pengguna() == null
                ? "Pengguna" : com.smpn147.bimbingan.auth.Session.pengguna().namaGuru();
        String namaDepan = nama.split(",")[0].trim();
        if (namaDepan.toLowerCase().startsWith("dra.") || namaDepan.toLowerCase().startsWith("drs.")) {
            namaDepan = namaDepan.substring(4).trim();
        }
        sapaan.setText("Selamat datang, " + namaDepan + " - " + TANGGAL.format(LocalDate.now()));

        Statistik stat = DashboardDao.statistik();
        barisStatistik.removeAll();
        barisStatistik.add(tile(String.valueOf(stat.siswa()), "Siswa aktif", Icons.Type.USERS));
        barisStatistik.add(tile(String.valueOf(stat.kelas()), "Kelas", Icons.Type.LAYERS));
        barisStatistik.add(tile(String.valueOf(stat.guru()), "Guru aktif", Icons.Type.USER_CHECK));
        barisStatistik.add(tile(String.valueOf(stat.catatanBulanIni()), "Catatan bulan ini",
                Icons.Type.ACTIVITY));
        barisStatistik.add(tile(String.valueOf(stat.bimbinganBulanIni()), "Bimbingan bulan ini",
                Icons.Type.MESSAGE));
        barisStatistik.revalidate();
        barisStatistik.repaint();

        modelCatatan.setRowCount(0);
        for (Object[] r : DashboardDao.catatanTerbaru(5)) {
            modelCatatan.addRow(new Object[]{formatTanggal(r[0]), r[1], r[2], r[3]});
        }
        modelKelas.setRowCount(0);
        for (Object[] r : DashboardDao.siswaPerKelas()) {
            modelKelas.addRow(new Object[]{r[0], r[1]});
        }
        modelPerhatian.setRowCount(0);
        for (Object[] r : DashboardDao.siswaPerluPerhatian(5)) {
            modelPerhatian.addRow(new Object[]{r[0], r[1]});
        }
    }

    private JComponent tile(String nilai, String keterangan, Icons.Type ikon) {
        RoundedPanel tile = new RoundedPanel(new BorderLayout(10, 0));
        tile.setFillColor(Color.WHITE);
        tile.setBorderColor(Theme.BORDER);
        tile.setArc(9);
        tile.setBorder(new EmptyBorder(12, 14, 12, 14));

        tile.add(Ui.iconTile(ikon, 32, Theme.BLUE_TINT, Theme.PRIMARY, 8), BorderLayout.WEST);

        JPanel teks = Ui.vbox();
        teks.add(Ui.label(nilai, 19, Font.BOLD, Theme.TEXT));
        JLabel label = Ui.label(keterangan, 9.5, Font.PLAIN, Theme.MUTED);
        label.setBorder(new EmptyBorder(2, 0, 0, 0));
        teks.add(label);
        tile.add(teks, BorderLayout.CENTER);
        tile.setPreferredSize(new Dimension(180, 64));
        return tile;
    }

    private String formatTanggal(Object nilai) {
        if (nilai instanceof java.sql.Date d) {
            return TANGGAL.format(d.toLocalDate());
        }
        if (nilai instanceof LocalDate d) {
            return TANGGAL.format(d);
        }
        return nilai == null ? "-" : nilai.toString();
    }
}
