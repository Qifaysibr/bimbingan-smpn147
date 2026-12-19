package com.smpn147.bimbingan.report;

import java.awt.Color;

/**
 * Permukaan gambar abstrak untuk laporan: dipakai bersama oleh pencetakan
 * (AWT) dan ekspor PDF agar tata letak keduanya sama.
 */
interface LaporanSurface {

    void setFont(boolean tebal, float ukuran);

    double lebarTeks(String teks);

    double tinggiBaris();

    double naik();

    void teks(String teks, double x, double garisDasar);

    void garis(double x1, double y1, double x2, double y2, double tebal);

    void isiKotak(double x, double y, double lebar, double tinggi, Color warna);

    void klip(double x, double y, double lebar, double tinggi);

    void bukaKlip();
}
