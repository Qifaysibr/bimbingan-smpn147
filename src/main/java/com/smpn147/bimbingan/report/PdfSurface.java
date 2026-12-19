package com.smpn147.bimbingan.report;

import java.awt.Color;
import java.util.Locale;

/**
 * Permukaan gambar yang menulis perintah PDF (teks vektor, garis, kotak).
 * Koordinat masukan memakai titik asal kiri-atas seperti Java2D; saat ditulis
 * ke PDF sumbu Y dibalik sesuai standar PDF.
 */
final class PdfSurface implements LaporanSurface {

    /** Lebar glif Times-Roman untuk kode ASCII 32..126 (per 1000 em). */
    private static final int[] LEBAR_BIASA = {
        250, 333, 408, 500, 500, 833, 778, 333, 333, 333, 500, 564, 250, 333, 250, 278,
        500, 500, 500, 500, 500, 500, 500, 500, 500, 500, 278, 278, 564, 564, 564, 444,
        921, 722, 667, 667, 722, 611, 556, 722, 722, 333, 389, 722, 611, 889, 722, 722,
        556, 722, 667, 556, 611, 722, 722, 944, 722, 722, 611, 333, 278, 333, 469, 500,
        333, 444, 500, 444, 500, 444, 333, 500, 500, 278, 278, 500, 278, 778, 500, 500,
        500, 500, 333, 389, 278, 500, 500, 722, 500, 500, 444, 480, 200, 480, 541
    };

    /** Lebar glif Times-Bold untuk kode ASCII 32..126 (per 1000 em). */
    private static final int[] LEBAR_TEBAL = {
        250, 333, 555, 500, 500, 1000, 833, 278, 333, 333, 500, 570, 250, 333, 250, 278,
        500, 500, 500, 500, 500, 500, 500, 500, 500, 500, 333, 333, 570, 570, 570, 500,
        930, 722, 667, 722, 722, 667, 611, 778, 778, 389, 500, 778, 667, 944, 722, 778,
        611, 778, 722, 556, 667, 722, 722, 1000, 722, 722, 667, 333, 278, 333, 581, 500,
        333, 500, 556, 444, 556, 444, 333, 500, 556, 278, 333, 556, 278, 833, 556, 500,
        556, 556, 444, 389, 333, 556, 500, 722, 500, 500, 444, 394, 220, 394, 520
    };

    private final double tinggiHalaman;
    private final StringBuilder isi = new StringBuilder();
    private boolean tebal;
    private double ukuran = 8;

    PdfSurface(double tinggiHalaman) {
        this.tinggiHalaman = tinggiHalaman;
    }

    String isi() {
        return isi.toString();
    }

    @Override
    public void setFont(boolean tebal, float ukuran) {
        this.tebal = tebal;
        this.ukuran = ukuran;
    }

    @Override
    public double lebarTeks(String teks) {
        if (teks == null || teks.isEmpty()) {
            return 0;
        }
        int[] tabel = tebal ? LEBAR_TEBAL : LEBAR_BIASA;
        double total = 0;
        for (int i = 0; i < teks.length(); i++) {
            char c = teks.charAt(i);
            total += c >= 32 && c <= 126 ? tabel[c - 32] : 500;
        }
        return total * ukuran / 1000.0;
    }

    @Override
    public double tinggiBaris() {
        return ukuran * 1.18;
    }

    @Override
    public double naik() {
        return ukuran * 0.9;
    }

    @Override
    public void teks(String teks, double x, double garisDasar) {
        if (teks == null || teks.isEmpty()) {
            return;
        }
        isi.append("BT /").append(tebal ? "F2" : "F1").append(' ').append(n(ukuran))
                .append(" Tf 1 0 0 1 ").append(n(x)).append(' ')
                .append(n(tinggiHalaman - garisDasar)).append(" Tm (")
                .append(escape(teks)).append(") Tj ET\n");
    }

    @Override
    public void garis(double x1, double y1, double x2, double y2, double tebalGaris) {
        isi.append("q ").append(n(tebalGaris)).append(" w ")
                .append(n(x1)).append(' ').append(n(tinggiHalaman - y1)).append(" m ")
                .append(n(x2)).append(' ').append(n(tinggiHalaman - y2)).append(" l S Q\n");
    }

    @Override
    public void isiKotak(double x, double y, double lebar, double tinggi, Color warna) {
        isi.append("q ").append(n(warna.getRed() / 255.0)).append(' ')
                .append(n(warna.getGreen() / 255.0)).append(' ')
                .append(n(warna.getBlue() / 255.0)).append(" rg ")
                .append(n(x)).append(' ').append(n(tinggiHalaman - y - tinggi)).append(' ')
                .append(n(lebar)).append(' ').append(n(tinggi)).append(" re f Q\n");
    }

    @Override
    public void klip(double x, double y, double lebar, double tinggi) {
        isi.append("q ").append(n(x)).append(' ')
                .append(n(tinggiHalaman - y - tinggi)).append(' ')
                .append(n(lebar)).append(' ').append(n(tinggi)).append(" re W n\n");
    }

    @Override
    public void bukaKlip() {
        isi.append("Q\n");
    }

    private static String n(double nilai) {
        if (Math.abs(nilai - Math.rint(nilai)) < 0.005) {
            return Long.toString(Math.round(nilai));
        }
        return String.format(Locale.ROOT, "%.2f", nilai);
    }

    private static String escape(String teks) {
        StringBuilder hasil = new StringBuilder(teks.length());
        for (int i = 0; i < teks.length(); i++) {
            char c = teks.charAt(i);
            if (c == '(' || c == ')' || c == '\\') {
                hasil.append('\\');
            }
            if (c < 32) {
                hasil.append(' ');
            } else if (c > 255) {
                hasil.append('?');
            } else {
                hasil.append(c);
            }
        }
        return hasil.toString();
    }
}
