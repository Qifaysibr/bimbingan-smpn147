package com.smpn147.bimbingan.report;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Kerangka laporan resmi: kop surat SMP Negeri 147 Jakarta, judul, baris
 * informasi (filter/ringkasan), tabel yang berpindah halaman otomatis, serta
 * tanda tangan Kepala Sekolah bertanggal Jakarta.
 *
 * <p>Laporan bisa dicetak ke printer ({@link #print}) atau diekspor menjadi
 * berkas PDF ({@link #simpanPdf}); keduanya memakai tata letak yang sama.</p>
 */
public class LaporanTabelCetak implements Printable {

    private static final Locale INDONESIA = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter TANGGAL_LAPORAN =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", INDONESIA);

    /** Tinggi blok tanda tangan (pt) yang dicadangkan di halaman terakhir. */
    private static final double TINGGI_TTD = 118;

    /** Ukuran kertas A4 landscape yang dipakai untuk ekspor PDF. */
    private static final double LEBAR_A4 = 842;
    private static final double TINGGI_A4 = 595;

    private final String judul;
    private final List<String> info;
    private final String[] kolom;
    private final double[] bobot;
    private final boolean[] tengah;
    private final List<String[]> baris;
    private final LocalDate tanggalLaporan;

    /**
     * @param judul  judul laporan (mis. "LAPORAN DATA SISWA")
     * @param info   baris keterangan di bawah judul (filter, jumlah data, pencetak)
     * @param kolom  kepala kolom tabel
     * @param bobot  bobot lebar kolom (dijumlahkan lalu dinormalisasi)
     * @param tengah kolom yang teksnya ditengahkan (boleh null)
     * @param baris  isi tabel, tiap baris sepanjang {@code kolom}
     */
    protected LaporanTabelCetak(String judul, List<String> info, String[] kolom,
            double[] bobot, boolean[] tengah, List<String[]> baris) {
        if (kolom == null || kolom.length == 0) {
            throw new IllegalArgumentException("Laporan butuh minimal satu kolom.");
        }
        this.judul = judul;
        this.info = info == null ? List.of() : List.copyOf(info);
        this.kolom = kolom.clone();
        this.bobot = bobot == null || bobot.length != kolom.length
                ? bobotSama(kolom.length) : bobot.clone();
        this.tengah = tengah == null || tengah.length != kolom.length
                ? new boolean[kolom.length] : tengah.clone();
        List<String[]> aman = new ArrayList<>();
        if (baris != null) {
            for (String[] isi : baris) {
                String[] salinan = new String[kolom.length];
                Arrays.fill(salinan, "");
                if (isi != null) {
                    System.arraycopy(isi, 0, salinan, 0, Math.min(isi.length, kolom.length));
                }
                aman.add(salinan);
            }
        }
        this.baris = List.copyOf(aman);
        this.tanggalLaporan = LocalDate.now();
    }

    private static double[] bobotSama(int jumlah) {
        double[] hasil = new double[jumlah];
        Arrays.fill(hasil, 1.0);
        return hasil;
    }

    // ---------------------------------------------------------------- keluaran

    @Override
    public int print(Graphics graphics, PageFormat pf, int pageIndex) {
        if (!(graphics instanceof Graphics2D)) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            LaporanSurface permukaan = new AwtSurface(g);
            TataLetak tata = tataLetak(permukaan, pf);
            if (pageIndex < 0 || pageIndex >= tata.mulai.length) {
                return NO_SUCH_PAGE;
            }
            gambarHalaman(permukaan, pf, tata, pageIndex);
            return PAGE_EXISTS;
        } finally {
            g.dispose();
        }
    }

    /** Simpan laporan sebagai berkas PDF A4 landscape (teks vektor). */
    public void simpanPdf(File berkas) throws IOException {
        PageFormat pf = halamanPdf();
        TataLetak tata = tataLetak(new PdfSurface(TINGGI_A4), pf);
        List<PdfSurface> halaman = new ArrayList<>();
        for (int i = 0; i < tata.mulai.length; i++) {
            PdfSurface permukaan = new PdfSurface(TINGGI_A4);
            gambarHalaman(permukaan, pf, tata, i);
            halaman.add(permukaan);
        }
        PdfDokumen.tulis(berkas, halaman, (int) LEBAR_A4, (int) TINGGI_A4);
    }

    private static PageFormat halamanPdf() {
        Paper kertas = new Paper();
        kertas.setSize(LEBAR_A4, TINGGI_A4);
        kertas.setImageableArea(36, 36, LEBAR_A4 - 72, TINGGI_A4 - 72);
        PageFormat pf = new PageFormat();
        pf.setPaper(kertas);
        pf.setOrientation(PageFormat.PORTRAIT);
        return pf;
    }

    // ------------------------------------------------------------------ tata letak

    private static final class TataLetak {
        double kiri;
        double kanan;
        double bawah;
        double atasPertama;
        double atasLanjutan;
        double[] tinggiBaris;
        double[] lebarKolom;
        int[] mulai;
        int[] akhir;
        int halamanTandaTangan;
    }

    private TataLetak tataLetak(LaporanSurface s, PageFormat pf) {
        TataLetak t = new TataLetak();
        t.kiri = pf.getImageableX() + 20;
        t.kanan = pf.getImageableX() + pf.getImageableWidth() - 20;
        t.bawah = pf.getImageableY() + pf.getImageableHeight() - 32;

        double jumlahBobot = 0;
        for (double b : bobot) {
            jumlahBobot += b;
        }
        double lebarIsi = t.kanan - t.kiri;
        t.lebarKolom = new double[bobot.length];
        for (int i = 0; i < bobot.length; i++) {
            t.lebarKolom[i] = lebarIsi * bobot[i] / jumlahBobot;
        }

        t.atasPertama = gambarKepala(s, pf, t, true, false);
        t.atasLanjutan = gambarKepala(s, pf, t, false, false);

        s.setFont(false, 7.5f);
        t.tinggiBaris = new double[baris.size()];
        for (int i = 0; i < baris.size(); i++) {
            String[] isi = baris.get(i);
            int maks = 1;
            for (int k = 0; k < isi.length; k++) {
                maks = Math.max(maks, potong(isi[k], s, t.lebarKolom[k] - 6).size());
            }
            t.tinggiBaris[i] = maks * s.tinggiBaris() + 5;
        }

        List<Integer> mulai = new ArrayList<>();
        List<Integer> akhir = new ArrayList<>();
        int i = 0;
        while (true) {
            double atas = mulai.isEmpty() ? t.atasPertama : t.atasLanjutan;
            double sisa = t.bawah - atas;
            int awal = i;
            double pakai = 0;
            while (i < baris.size() && pakai + t.tinggiBaris[i] <= sisa) {
                pakai += t.tinggiBaris[i];
                i++;
            }
            if (i == awal && i < baris.size()) {
                // Pengaman bila satu baris lebih tinggi dari ruang halaman.
                i++;
            }
            mulai.add(awal);
            akhir.add(i);
            if (i >= baris.size()) {
                break;
            }
        }

        // Pastikan blok tanda tangan muat di halaman terakhir. Bila tidak,
        // susun ulang baris terakhir sehingga halaman penutup tetap berisi data.
        int halamanTerakhir = mulai.size() - 1;
        double pakai = 0;
        for (int r = mulai.get(halamanTerakhir); r < akhir.get(halamanTerakhir); r++) {
            pakai += t.tinggiBaris[r];
        }
        double atas = halamanTerakhir == 0 ? t.atasPertama : t.atasLanjutan;
        if (pakai + TINGGI_TTD > t.bawah - atas) {
            int sisaMulai = mulai.get(halamanTerakhir);
            while (mulai.size() > halamanTerakhir) {
                mulai.remove(mulai.size() - 1);
                akhir.remove(akhir.size() - 1);
            }
            int i2 = sisaMulai;
            while (i2 < baris.size()) {
                double top = mulai.isEmpty() ? t.atasPertama : t.atasLanjutan;
                double semua = 0;
                for (int r = i2; r < baris.size(); r++) {
                    semua += t.tinggiBaris[r];
                }
                if (semua + TINGGI_TTD <= t.bawah - top) {
                    mulai.add(i2);
                    akhir.add(baris.size());
                    i2 = baris.size();
                    break;
                }
                double pakai2 = 0;
                int j = i2;
                while (j < baris.size() && pakai2 + t.tinggiBaris[j] <= t.bawah - top) {
                    pakai2 += t.tinggiBaris[j];
                    j++;
                }
                if (j >= baris.size()) {
                    // Semua sisa muat, tetapi tanpa ruang tanda tangan:
                    // sisakan baris terakhir untuk halaman penutup.
                    j = baris.size() - 1;
                }
                if (j <= i2) {
                    j = i2 + 1;
                }
                mulai.add(i2);
                akhir.add(j);
                i2 = j;
            }
            halamanTerakhir = mulai.size() - 1;
        }
        t.halamanTandaTangan = halamanTerakhir;

        t.mulai = mulai.stream().mapToInt(Integer::intValue).toArray();
        t.akhir = akhir.stream().mapToInt(Integer::intValue).toArray();
        return t;
    }

    // --------------------------------------------------------------------- gambar

    private void gambarHalaman(LaporanSurface s, PageFormat pf, TataLetak t, int halaman) {
        double y = gambarKepala(s, pf, t, halaman == 0, true);

        for (int r = t.mulai[halaman]; r < t.akhir[halaman]; r++) {
            y = gambarBaris(s, t, r, y);
        }

        if (halaman == t.halamanTandaTangan) {
            gambarTandaTangan(s, t);
        }

        s.setFont(false, 7f);
        String nomor = "Halaman " + (halaman + 1) + " dari " + t.mulai.length;
        s.teks(nomor, (t.kiri + t.kanan - s.lebarTeks(nomor)) / 2.0,
                pf.getImageableY() + pf.getImageableHeight() - 12);
    }

    /**
     * Menggambar kepala halaman (kop + judul pada halaman pertama, atau baris
     * ringkas pada halaman lanjutan) lalu kepala tabel. Bila {@code gambar}
     * false hanya menghitung tinggi, dipakai saat menyusun tata letak.
     */
    private double gambarKepala(LaporanSurface s, PageFormat pf, TataLetak t,
            boolean pertama, boolean gambar) {
        double y = pf.getImageableY() + 18;
        if (pertama) {
            y = kopSurat(s, t.kiri, t.kanan, y, gambar);
            y += 8;
            y = judulLaporan(s, t.kiri, t.kanan, y, gambar);
            y += 10;
        } else {
            s.setFont(true, 8f);
            if (gambar) {
                String teks = judul + " - " + IdentitasSekolah.namaPendek()
                        .toUpperCase(INDONESIA) + " (lanjutan)";
                s.teks(teks, t.kiri, y + s.naik());
            }
            y += s.tinggiBaris() + 6;
        }
        return kepalaTabel(s, t, y, gambar);
    }

    private double kopSurat(LaporanSurface s, double kiri, double kanan, double y,
            boolean gambar) {
        double tengah = (kiri + kanan) / 2;
        y = barisTengah(s, IdentitasSekolah.instansi(), true, 10f, tengah, y, gambar);
        y = barisTengah(s, IdentitasSekolah.dinas(), true, 11f, tengah, y, gambar);
        y = barisTengah(s, IdentitasSekolah.nama(), true, 14f, tengah, y, gambar);
        y += 1;
        y = barisTengah(s, IdentitasSekolah.alamat(), false, 8.5f, tengah, y, gambar);
        y = barisTengah(s, IdentitasSekolah.kontak(), false, 8.5f, tengah, y, gambar);
        if (gambar) {
            s.garis(kiri, y + 2, kanan, y + 2, 1.4);
            s.garis(kiri, y + 5, kanan, y + 5, 0.6);
        }
        return y + 10;
    }

    private static double barisTengah(LaporanSurface s, String teks, boolean tebal,
            float ukuran, double tengah, double y, boolean gambar) {
        s.setFont(tebal, ukuran);
        if (gambar) {
            s.teks(teks, tengah - s.lebarTeks(teks) / 2.0, y + s.naik());
        }
        return y + s.tinggiBaris() + 1;
    }

    private double judulLaporan(LaporanSurface s, double kiri, double kanan, double y,
            boolean gambar) {
        double tengah = (kiri + kanan) / 2;
        s.setFont(true, 13f);
        if (gambar) {
            double lebar = s.lebarTeks(judul);
            double x = tengah - lebar / 2.0;
            s.teks(judul, x, y + s.naik());
            s.garis(x, y + s.naik() + 2, x + lebar, y + s.naik() + 2, 0.9);
        }
        y += s.tinggiBaris() + 5;

        s.setFont(false, 8.5f);
        List<String> rapi = new ArrayList<>();
        for (String teks : info) {
            rapi.add(pasKan(teks, s, kanan - kiri));
        }
        if (gambar) {
            for (int i = 0; i < rapi.size(); i++) {
                s.teks(rapi.get(i), kiri, y + s.naik() + (double) i * s.tinggiBaris());
            }
        }
        return y + rapi.size() * s.tinggiBaris() + 2;
    }

    private double kepalaTabel(LaporanSurface s, TataLetak t, double y, boolean gambar) {
        s.setFont(true, 7.5f);
        double tinggi = s.tinggiBaris() + 7;
        if (gambar) {
            s.isiKotak(t.kiri, y, t.kanan - t.kiri, tinggi, new Color(0xE9, 0xE9, 0xE9));
            double x = t.kiri;
            for (int i = 0; i < kolom.length; i++) {
                double lebar = t.lebarKolom[i];
                String teks = pasKan(kolom[i], s, lebar - 6);
                double teksX = tengah[i]
                        ? x + (lebar - s.lebarTeks(teks)) / 2.0 : x + 3;
                s.teks(teks, teksX, y + 3 + s.naik());
                s.garis(x, y, x, y + tinggi, 1.0);
                x += lebar;
            }
            s.garis(t.kanan, y, t.kanan, y + tinggi, 1.0);
            s.garis(t.kiri, y, t.kanan, y, 1.0);
            s.garis(t.kiri, y + tinggi, t.kanan, y + tinggi, 1.0);
        }
        return y + tinggi;
    }

    private double gambarBaris(LaporanSurface s, TataLetak t, int indeks, double y) {
        String[] isi = baris.get(indeks);
        double tinggi = t.tinggiBaris[indeks];
        s.setFont(false, 7.5f);

        double x = t.kiri;
        for (int k = 0; k < isi.length; k++) {
            double lebar = t.lebarKolom[k];
            List<String> potongan = potong(isi[k], s, lebar - 6);
            s.klip(x + 1, y, lebar - 2, tinggi);
            for (int b = 0; b < potongan.size(); b++) {
                String teks = potongan.get(b);
                double teksX = tengah[k]
                        ? x + (lebar - s.lebarTeks(teks)) / 2.0 : x + 3;
                s.teks(teks, teksX, y + 3 + s.naik() + (double) b * s.tinggiBaris());
            }
            s.bukaKlip();
            s.garis(x, y, x, y + tinggi, 1.0);
            x += lebar;
        }
        s.garis(t.kanan, y, t.kanan, y + tinggi, 1.0);
        s.garis(t.kiri, y + tinggi, t.kanan, y + tinggi, 1.0);
        return y + tinggi;
    }

    private void gambarTandaTangan(LaporanSurface s, TataLetak t) {
        double y = t.bawah - TINGGI_TTD;
        double x = t.kanan - 230;
        s.setFont(false, 9f);
        s.teks(IdentitasSekolah.kota() + ", "
                + tanggalLaporan.format(TANGGAL_LAPORAN), x, y + s.naik());
        y += s.tinggiBaris();
        s.teks("Kepala " + IdentitasSekolah.namaPendek() + ",", x, y + s.naik());
        y += s.tinggiBaris() + 46;

        s.setFont(true, 9.5f);
        String nama = IdentitasSekolah.kepalaSekolah();
        s.teks(nama, x, y + s.naik());
        s.garis(x, y + s.naik() + 1.5, x + s.lebarTeks(nama), y + s.naik() + 1.5, 0.7);
        y += s.tinggiBaris();

        s.setFont(false, 8.5f);
        String nip = IdentitasSekolah.nipKepalaSekolah();
        String barisNip = nip.isBlank() ? "NIP. ..........................................."
                : "NIP. " + nip;
        s.teks(barisNip, x, y + s.naik());
    }

    // --------------------------------------------------------------------- bantu

    static String aman(String nilai) {
        return nilai == null ? "" : nilai.replace('\n', ' ').replace('\r', ' ').trim();
    }

    private static String pasKan(String teks, LaporanSurface s, double lebar) {
        if (s.lebarTeks(teks) <= lebar) {
            return teks;
        }
        String hasil = teks;
        while (hasil.length() > 1 && s.lebarTeks(hasil + "...") > lebar) {
            hasil = hasil.substring(0, hasil.length() - 1);
        }
        return hasil + "...";
    }

    /** Pecah teks menjadi paling banyak tiga baris sesuai lebar kolom. */
    private static List<String> potong(String teks, LaporanSurface s, double lebar) {
        List<String> semua = new ArrayList<>();
        if (teks == null || teks.isEmpty()) {
            semua.add("");
            return semua;
        }
        StringBuilder barisTeks = new StringBuilder();
        for (String kata : teks.split("\\s+")) {
            String calon = barisTeks.length() == 0 ? kata : barisTeks + " " + kata;
            if (barisTeks.length() == 0 || s.lebarTeks(calon) <= lebar) {
                barisTeks.setLength(0);
                barisTeks.append(calon);
            } else {
                semua.add(barisTeks.toString());
                barisTeks.setLength(0);
                barisTeks.append(kata);
            }
        }
        if (barisTeks.length() > 0) {
            semua.add(barisTeks.toString());
        }
        if (semua.size() > 3) {
            List<String> tampil = new ArrayList<>(semua.subList(0, 3));
            String akhir = tampil.get(2);
            while (akhir.length() > 1 && s.lebarTeks(akhir + "...") > lebar) {
                akhir = akhir.substring(0, akhir.length() - 1);
            }
            tampil.set(2, akhir + "...");
            return tampil;
        }
        return semua;
    }
}
