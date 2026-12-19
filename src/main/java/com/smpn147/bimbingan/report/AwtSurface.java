package com.smpn147.bimbingan.report;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

/** Permukaan gambar berbasis Java2D, dipakai saat mencetak ke printer. */
final class AwtSurface implements LaporanSurface {

    private final Graphics2D g;
    private FontMetrics metrik;

    AwtSurface(Graphics2D g) {
        this.g = g;
    }

    @Override
    public void setFont(boolean tebal, float ukuran) {
        g.setFont(new Font(Font.SERIF, tebal ? Font.BOLD : Font.PLAIN, 10)
                .deriveFont(ukuran));
        metrik = g.getFontMetrics();
    }

    @Override
    public double lebarTeks(String teks) {
        return metrik.stringWidth(teks);
    }

    @Override
    public double tinggiBaris() {
        return metrik.getHeight();
    }

    @Override
    public double naik() {
        return metrik.getAscent();
    }

    @Override
    public void teks(String teks, double x, double garisDasar) {
        g.drawString(teks, (float) x, (float) garisDasar);
    }

    @Override
    public void garis(double x1, double y1, double x2, double y2, double tebal) {
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke((float) tebal));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    @Override
    public void isiKotak(double x, double y, double lebar, double tinggi, Color warna) {
        g.setColor(warna);
        g.fill(new Rectangle2D.Double(x, y, lebar, tinggi));
        g.setColor(Color.BLACK);
    }

    @Override
    public void klip(double x, double y, double lebar, double tinggi) {
        g.setClip(new Rectangle2D.Double(x, y, lebar, tinggi));
    }

    @Override
    public void bukaKlip() {
        g.setClip(null);
    }
}
