package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Font;

/** Palet, font, dan konstanta desain Aplikasi Bimbingan Siswa SMPN 147. */
public final class Theme {

    public static final Color NAVY = Color.decode("#172B4D");
    public static final Color NAVY_ACTIVE = Color.decode("#1D3A63");
    public static final Color PRIMARY = Color.decode("#2563EB");
    public static final Color PRIMARY_DARK = Color.decode("#1D4ED8");
    public static final Color PRIMARY_DEEP = Color.decode("#1E40AF");
    public static final Color LIGHT_BLUE = Color.decode("#60A5FA");
    public static final Color BG = Color.decode("#F4F7FB");
    public static final Color CARD = Color.decode("#FFFFFF");
    public static final Color BORDER = Color.decode("#E2E8F0");
    public static final Color TEXT = Color.decode("#1E293B");
    public static final Color MUTED = Color.decode("#64748B");
    public static final Color DANGER = Color.decode("#EF4444");
    public static final Color DANGER_DARK = Color.decode("#DC2626");
    public static final Color SUCCESS = Color.decode("#16A34A");
    public static final Color SUCCESS_DARK = Color.decode("#15803D");
    public static final Color WARNING = Color.decode("#F59E0B");
    public static final Color WARNING_DARK = Color.decode("#B45309");

    public static final Color NAV_TEXT = Color.decode("#CBD5E1");
    public static final Color NAV_MUTED = Color.decode("#64748B");
    public static final Color NAV_ICON = Color.decode("#94A3B8");

    public static final Color SOFT_BG = Color.decode("#F8FAFC");
    public static final Color SOFT_BORDER = Color.decode("#EEF2F6");
    public static final Color LINE = Color.decode("#F1F5F9");
    public static final Color SLATE_100 = Color.decode("#F1F5F9");
    public static final Color SLATE_200 = Color.decode("#E2E8F0");
    public static final Color SLATE_300 = Color.decode("#CBD5E1");
    public static final Color SLATE_400 = Color.decode("#94A3B8");
    public static final Color SLATE_500 = Color.decode("#64748B");
    public static final Color SLATE_600 = Color.decode("#475569");
    public static final Color SLATE_700 = Color.decode("#334155");

    public static final Color BLUE_TINT = Color.decode("#EFF6FF");
    public static final Color BLUE_TINT_2 = Color.decode("#DBEAFE");
    public static final Color BLUE_BORDER = Color.decode("#BFDBFE");
    public static final Color GREEN_TINT = Color.decode("#F0FDF4");
    public static final Color GREEN_TINT_2 = Color.decode("#DCFCE7");
    public static final Color GREEN_BORDER = Color.decode("#BBF7D0");
    public static final Color AMBER_TINT = Color.decode("#FFFBEB");
    public static final Color AMBER_TINT_2 = Color.decode("#FEF3C7");
    public static final Color AMBER_BORDER = Color.decode("#FDE68A");
    public static final Color RED_TINT = Color.decode("#FEF2F2");
    public static final Color RED_TINT_2 = Color.decode("#FEE2E2");
    public static final Color RED_BORDER = Color.decode("#FECACA");

    public static final int SIDEBAR_WIDTH = 244;
    public static final int HEADER_HEIGHT = 78;
    public static final int CONTENT_PAD_V = 20;
    public static final int CONTENT_PAD_H = 24;
    public static final int GAP = 14;

    /** Skala minimum: teks 15% lebih besar daripada ukuran desain asli. */
    public static final double SKALA_MINIMUM = 1.15;

    /** Skala maksimum agar tata letak tetap rapi pada layar sangat besar. */
    public static final double SKALA_MAKSIMUM = 1.7;

    /** Skala desain acuan: aplikasi dirancang pada jendela 1366x768. */
    public static final int LEBAR_DESAIN = 1366;
    public static final int TINGGI_DESAIN = 768;

    private static double skala = SKALA_MINIMUM;

    public static final Font BASE_FONT = new Font("Segoe UI", Font.PLAIN, 12);

    private Theme() {
    }

    /** Skala UI yang sedang dipakai (font, tinggi baris, lebar sidebar). */
    public static double skala() {
        return skala;
    }

    /**
     * Ubah skala UI. Panggil sebelum komponen dibuat supaya berlaku menyeluruh.
     * Nilai di luar rentang wajar akan dipotong.
     */
    public static void setSkala(double nilai) {
        skala = Math.max(0.8, Math.min(2.5, nilai));
    }

    /**
     * Skala nyaman menurut ukuran layar: 1366x768 memakai skala minimum, layar
     * lebih besar otomatis membesar (jendela penuh tidak lagi terlihat kecil).
     */
    public static double skalaUntukLayar(int lebar, int tinggi) {
        double rasio = Math.min(lebar / (double) LEBAR_DESAIN, tinggi / (double) TINGGI_DESAIN);
        double hasil = SKALA_MINIMUM * rasio;
        return Math.max(SKALA_MINIMUM, Math.min(SKALA_MAKSIMUM, hasil));
    }

    /** Ukuran px desain dikonversi ke point Swing (96 DPI: 1 px = 0.75 pt). */
    public static Font font(double px, int style) {
        return BASE_FONT.deriveFont(style, (float) (px * 0.75 * skala));
    }

    /** Ukuran tetap (tinggi baris tabel, isian, tombol) yang ikut membesar bersama font. */
    public static int scaled(int px) {
        return Math.max(px, (int) Math.round(px * skala));
    }

    public static Color alpha(Color color, int a) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
    }
}
