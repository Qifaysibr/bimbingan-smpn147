package com.smpn147.bimbingan.report;

import com.smpn147.bimbingan.model.Models.Bimbingan;
import java.util.ArrayList;
import java.util.List;

/**
 * Laporan resmi bimbingan/konseling siswa: nomor bimbingan, jenis layanan,
 * guru pembimbing, tujuan, dan tindak lanjut.
 */
public final class LaporanBimbinganCetak extends LaporanTabelCetak {

    private static final String[] KOLOM = {"No", "Tanggal", "No. bimbingan", "NIS",
        "Nama siswa", "Kelas", "Jenis bimbingan", "Guru", "Tujuan", "Tindak lanjut"};
    private static final double[] BOBOT = {0.04, 0.08, 0.09, 0.07, 0.15, 0.06,
        0.11, 0.11, 0.15, 0.14};
    private static final boolean[] TENGAH = {true, true, true, true, false, true,
        false, false, false, false};

    public LaporanBimbinganCetak(List<Bimbingan> data, String periode, String kelas,
            String dicetakOleh) {
        super("LAPORAN BIMBINGAN SISWA", info(data, periode, kelas, dicetakOleh),
                KOLOM, BOBOT, TENGAH, baris(data));
    }

    private static List<String> info(List<Bimbingan> data, String periode, String kelas,
            String dicetakOleh) {
        List<String> info = new ArrayList<>();
        info.add("Kelas: " + kelas + "      Periode: " + periode);
        info.add("Jumlah sesi bimbingan: " + data.size()
                + (dicetakOleh == null || dicetakOleh.isBlank()
                        ? "" : "      Dicetak oleh: " + dicetakOleh));
        return info;
    }

    private static List<String[]> baris(List<Bimbingan> data) {
        List<String[]> hasil = new ArrayList<>();
        int nomor = 1;
        for (Bimbingan b : data) {
            hasil.add(new String[]{String.valueOf(nomor++), aman(b.tanggal()),
                aman(b.no()), aman(b.nis()), aman(b.siswa()), aman(b.kelas()),
                aman(b.jenis()), aman(b.guru()), aman(b.tujuan()),
                aman(b.tindakLanjut())});
        }
        return hasil;
    }
}
