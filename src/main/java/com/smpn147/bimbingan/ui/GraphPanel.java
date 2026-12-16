package com.smpn147.bimbingan.ui;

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
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Kanvas diagram sosiometri dengan node, panah, zoom, dan legenda. */
public class GraphPanel extends JPanel {

    private static final double LOGIC_W = 816;
    private static final double LOGIC_H = 274;

    private enum Style {
        POPULAR, MUTUAL, NORMAL, UNSELECTED, SMALL, REJECTED
    }

    private static final class Node {

        final String name;
        final String initials;
        final double x;
        final double y;
        final double radius;
        final Style style;

        Node(String name, String initials, double x, double y, double radius, Style style) {
            this.name = name;
            this.initials = initials;
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.style = style;
        }
    }

    private record Edge(int from, int to, boolean mutual, boolean negatif) {

        Edge(int from, int to, boolean mutual) {
            this(from, to, mutual, false);
        }
    }

    private final List<Node> nodes = new ArrayList<>();
    private final List<Edge> edges = new ArrayList<>();
    private double zoom = 1.0;
    private String mode = "Directed Graph";
    private String title = "Sosiometri Kelas VIII-A";

    public GraphPanel() {
        setOpaque(true);
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(700, 274));
        setMinimumSize(new Dimension(400, 240));
        setLayout(new BorderLayout());
        buildData();
        add(buildLegend(), BorderLayout.SOUTH);
    }

    private void buildData() {
        nodes.add(new Node("Aulia", "AP", 408, 132, 27, Style.POPULAR));
        nodes.add(new Node("Bima", "BM", 285, 62, 20, Style.MUTUAL));
        nodes.add(new Node("Citra", "CT", 545, 60, 20, Style.MUTUAL));
        nodes.add(new Node("Dewi", "DW", 650, 130, 20, Style.NORMAL));
        nodes.add(new Node("Eka", "EK", 560, 205, 20, Style.NORMAL));
        nodes.add(new Node("Fajar", "FJ", 270, 205, 20, Style.NORMAL));
        nodes.add(new Node("Gita", "GT", 150, 132, 20, Style.UNSELECTED));
        nodes.add(new Node("Hana", "HN", 180, 55, 18, Style.SMALL));
        nodes.add(new Node("Irfan", "IR", 675, 215, 18, Style.SMALL));
        nodes.add(new Node("Joko", "JK", 420, 232, 18, Style.SMALL));

        edges.add(new Edge(0, 1, true));
        edges.add(new Edge(0, 2, true));
        edges.add(new Edge(1, 2, true));
        edges.add(new Edge(3, 0, false));
        edges.add(new Edge(0, 4, false));
        edges.add(new Edge(5, 0, false));
        edges.add(new Edge(7, 1, false));
        edges.add(new Edge(2, 8, false));
        edges.add(new Edge(0, 9, false));
    }

    private JPanel buildLegend() {
        RoundedPanel box = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        box.setFillColor(new Color(255, 255, 255, 236));
        box.setBorderColor(Theme.SOFT_BORDER);
        box.setArc(8);
        box.setBorder(new EmptyBorder(6, 9, 6, 9));
        box.add(Ui.legendRow(Ui.line(Theme.SUCCESS), "Timbal balik"));
        box.add(Ui.legendRow(Ui.line(Theme.SLATE_400), "Satu arah"));
        box.add(Ui.legendRow(Ui.line(Theme.DANGER), "Tidak disukai"));
        box.add(Ui.legendRow(Ui.dot(Theme.DANGER, false), "Ditolak"));
        box.add(Ui.legendRow(Ui.dot(Theme.SLATE_300, true), "Belum dipilih"));
        box.add(Ui.legendRow(Ui.dot(Theme.PRIMARY, false), "Populer"));

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(0, 10, 10, 10));
        south.add(box, BorderLayout.WEST);
        return south;
    }

    /**
     * Isi diagram dari data sosiometri sungguhan.
     *
     * @param peserta   daftar nama siswa peserta kegiatan (boleh kosong)
     * @param pilihan   baris {nama pemilih, nama dipilih, jumlah, jenis}; jenis "NEGATIF"
     *                  berarti tidak disukai (kolom jenis boleh tidak ada = disukai)
     */
    public void setData(List<String> peserta, List<Object[]> semuaPilihan) {
        nodes.clear();
        edges.clear();

        List<Object[]> pilihan = new ArrayList<>();
        List<Object[]> penolakan = new ArrayList<>();
        Map<String, Integer> ditolak = new HashMap<>();
        if (semuaPilihan != null) {
            for (Object[] baris : semuaPilihan) {
                if (baris.length < 2 || baris[0] == null || baris[1] == null) {
                    continue;
                }
                if (baris.length > 3 && "NEGATIF".equals(String.valueOf(baris[3]))) {
                    penolakan.add(baris);
                    ditolak.merge(baris[1].toString(), 1, Integer::sum);
                } else {
                    pilihan.add(baris);
                }
            }
        }
        for (Object[] baris : penolakan) {
            // siswa yang hanya muncul di pilihan "tidak disukai" tetap digambar
            if (peserta == null || !peserta.contains(baris[0].toString())
                    || !peserta.contains(baris[1].toString())) {
                pilihan.add(new Object[]{baris[0], baris[1], 0, "NOL"});
            }
        }

        Set<String> nama = new LinkedHashSet<>();
        if (peserta != null) {
            nama.addAll(peserta);
        }
        Map<String, Integer> dipilih = new HashMap<>();
        if (pilihan != null) {
            for (Object[] baris : pilihan) {
                if (baris.length < 2 || baris[0] == null || baris[1] == null) {
                    continue;
                }
                String dari = baris[0].toString();
                String ke = baris[1].toString();
                nama.add(dari);
                nama.add(ke);
                if (!"NOL".equals(baris.length > 3 ? baris[3] : null)) {
                    dipilih.merge(ke, 1, Integer::sum);
                }
            }
        }
        // Siswa yang terlibat vote didahulukan supaya garis hubungan antar siswa
        // tidak hilang ketika anggota kelas lebih banyak dari kapasitas diagram.
        List<String> daftar = new ArrayList<>(nama);
        daftar.sort((a, b) -> {
            int selisih = Integer.compare(dipilih.getOrDefault(b, 0), dipilih.getOrDefault(a, 0));
            return selisih != 0 ? selisih : a.compareToIgnoreCase(b);
        });
        if (daftar.size() > 16) {
            daftar = new ArrayList<>(daftar.subList(0, 16));
        }
        if (daftar.isEmpty()) {
            repaint();
            return;
        }

        for (String n : daftar) {
            dipilih.putIfAbsent(n, 0);
        }
        Map<String, Integer> indeks = new HashMap<>();
        for (int i = 0; i < daftar.size(); i++) {
            indeks.put(daftar.get(i), i);
        }
        for (Object[] baris : pilihan) {
            if (!"NOL".equals(baris.length > 3 ? baris[3] : null)) {
                dipilih.merge(baris[1].toString(), 1, Integer::sum);
            }
        }
        int maksimal = dipilih.values().stream().mapToInt(Integer::intValue).max().orElse(0);

        double rx = 330;
        double ry = 96;
        int n = daftar.size();
        for (int i = 0; i < n; i++) {
            double sudut = (2 * Math.PI * i / n) - Math.PI / 2;
            double x = LOGIC_W / 2.0 + rx * Math.cos(sudut);
            double y = LOGIC_H / 2.0 + ry * Math.sin(sudut);
            int jumlah = dipilih.getOrDefault(daftar.get(i), 0);
            Style gaya;
            if (maksimal > 0 && jumlah == maksimal) {
                gaya = Style.POPULAR;
            } else if (jumlah == 0 && ditolak.getOrDefault(daftar.get(i), 0) > 0) {
                gaya = Style.REJECTED;
            } else if (jumlah == 0) {
                gaya = Style.UNSELECTED;
            } else {
                gaya = Style.NORMAL;
            }
            double radius = gaya == Style.POPULAR ? 26 : 20;
            nodes.add(new Node(namaPendek(daftar.get(i)), inisial(daftar.get(i)), x, y, radius, gaya));
        }

        {
            Set<String> pasangan = new java.util.HashSet<>();
            for (Object[] baris : pilihan) {
                pasangan.add(baris[0] + "->" + baris[1]);
            }
            for (Object[] baris : pilihan) {
                if ("NOL".equals(baris.length > 3 ? baris[3] : null)) {
                    continue;
                }
                Integer dari = indeks.get(baris[0].toString());
                Integer ke = indeks.get(baris[1].toString());
                if (dari == null || ke == null || dari.equals(ke)) {
                    continue;
                }
                boolean timbalBalik = pasangan.contains(baris[1] + "->" + baris[0]);
                if (timbalBalik && dari > ke) {
                    continue;
                }
                edges.add(new Edge(dari, ke, timbalBalik));
            }
            for (Object[] baris : penolakan) {
                Integer dari = indeks.get(baris[0].toString());
                Integer ke = indeks.get(baris[1].toString());
                if (dari == null || ke == null || dari.equals(ke)) {
                    continue;
                }
                edges.add(new Edge(dari, ke, false, true));
            }
        }
        repaint();
    }

    private static String namaPendek(String nama) {
        String bersih = nama.replaceAll("\\s*,\s*[A-Za-z.\s]+$", "").trim();
        String[] kata = bersih.split("\\s+");
        return kata.length == 0 ? bersih : kata[0];
    }

    private static String inisial(String nama) {
        String[] kata = nama.trim().split("\\s+");
        if (kata.length == 1) {
            return kata[0].substring(0, Math.min(2, kata[0].length())).toUpperCase();
        }
        return (kata[0].charAt(0) + "" + kata[1].charAt(0)).toUpperCase();
    }

    public void setZoom(double zoom) {        this.zoom = Math.max(0.5, Math.min(2.0, zoom));
        repaint();
    }

    public double getZoom() {
        return zoom;
    }

    public void resetZoom() {
        zoom = 1.0;
        repaint();
    }

    public void setMode(String mode) {
        this.mode = mode == null ? "Directed Graph" : mode;
        repaint();
    }

    public void setTitle(String title) {
        this.title = title == null ? "" : title;
        repaint();
    }

    public BufferedImage renderImage(double multiplier) {
        int w = Math.max(1, (int) Math.round(getWidth() * multiplier));
        int h = Math.max(1, (int) Math.round(getHeight() * multiplier));
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        try {
            g2.scale(multiplier, multiplier);
            paint(g2);
        } finally {
            g2.dispose();
        }
        return image;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setFont(Theme.font(9.5, Font.BOLD));
            g2.setColor(Theme.MUTED);
            g2.drawString(mode + " - " + title, 12, 18);

            double availableW = getWidth() - 34.0;
            double availableH = getHeight() - 34.0;
            double base = Math.min(availableW / LOGIC_W, availableH / LOGIC_H);

            AffineTransform old = g2.getTransform();
            g2.translate(getWidth() / 2.0, getHeight() / 2.0);
            g2.scale(base * zoom, base * zoom);
            g2.translate(-LOGIC_W / 2.0, -LOGIC_H / 2.0);

            for (Edge edge : edges) {
                drawEdge(g2, edge);
            }
            for (Node node : nodes) {
                drawNode(g2, node);
            }
            g2.setTransform(old);
        } finally {
            g2.dispose();
        }
    }

    private void drawEdge(Graphics2D g2, Edge edge) {
        Node from = nodes.get(edge.from());
        Node to = nodes.get(edge.to());
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            return;
        }
        double ux = dx / length;
        double uy = dy / length;

        double offset = edge.mutual() ? 2.6 : (edge.negatif() ? -3.2 : 0);
        double px = -uy * offset;
        double py = ux * offset;

        double startX = from.x + ux * (from.radius + 2) + px;
        double startY = from.y + uy * (from.radius + 2) + py;
        double endX = to.x - ux * (to.radius + 4) + px;
        double endY = to.y - uy * (to.radius + 4) + py;

        Color color = edge.negatif() ? Theme.DANGER
                : edge.mutual() ? Theme.SUCCESS : Theme.SLATE_400;
        g2.setColor(color);
        if (edge.negatif()) {
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{5f, 4f}, 0f));
        } else {
            g2.setStroke(new BasicStroke(edge.mutual() ? 1.8f : 1.5f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }
        g2.draw(new Line2D.Double(startX, startY, endX, endY));

        double angle = Math.atan2(endY - startY, endX - startX);
        double head = 7.0;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(endX, endY);
        arrow.lineTo(endX - head * Math.cos(angle - Math.PI / 6),
                endY - head * Math.sin(angle - Math.PI / 6));
        arrow.lineTo(endX - head * Math.cos(angle + Math.PI / 6),
                endY - head * Math.sin(angle + Math.PI / 6));
        arrow.closePath();
        g2.fill(arrow);
    }

    private void drawNode(Graphics2D g2, Node node) {
        int r = (int) node.radius;
        int x = (int) (node.x - r);
        int y = (int) (node.y - r);

        if (node.style == Style.POPULAR) {
            g2.setColor(Theme.BLUE_BORDER);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(x - 5, y - 5, r * 2 + 10, r * 2 + 10);
        }

        Color fill = Color.WHITE;
        Color border = Theme.SLATE_300;
        Color textColor = Theme.SLATE_700;

        switch (node.style) {
            case POPULAR -> {
                fill = Theme.PRIMARY;
                border = Theme.PRIMARY_DARK;
                textColor = Color.WHITE;
            }
            case MUTUAL -> border = Theme.SUCCESS;
            case REJECTED -> {
                fill = Theme.RED_TINT_2;
                border = Theme.DANGER;
                textColor = Theme.DANGER_DARK;
            }
            case UNSELECTED -> {
                fill = Theme.SOFT_BG;
                border = Theme.SLATE_300;
                textColor = Theme.SLATE_400;
            }
            default -> {
            }
        }

        g2.setColor(fill);
        g2.fillOval(x, y, r * 2, r * 2);
        g2.setColor(border);
        if (node.style == Style.UNSELECTED) {
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{4f, 3f}, 0f));
        } else {
            g2.setStroke(new BasicStroke(1.5f));
        }
        g2.drawOval(x, y, r * 2, r * 2);

        g2.setColor(textColor);
        g2.setFont(Theme.font(node.style == Style.SMALL ? 9 : 9.5, Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(node.initials, (float) (node.x - fm.stringWidth(node.initials) / 2.0),
                (float) (node.y + fm.getAscent() / 2.0 - 1));

        g2.setFont(Theme.font(node.style == Style.SMALL ? 9 : 9.5, Font.PLAIN));
        g2.setColor(node.style == Style.UNSELECTED ? Theme.SLATE_400 : Theme.SLATE_600);
        FontMetrics nfm = g2.getFontMetrics();
        float labelX = (float) (node.x - nfm.stringWidth(node.name) / 2.0);
        float labelY = (float) (node.y + node.radius + nfm.getAscent() + 3);
        g2.drawString(node.name, labelX, labelY);
    }
}
