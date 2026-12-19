package com.smpn147.bimbingan.report;

import com.smpn147.bimbingan.model.Models.CatatanPerilaku;
import java.util.ArrayList;
import java.util.List;

/**
 * Laporan resmi perilaku siswa: daftar catatan perilaku beserta status, jenis,
 * deskripsi, tindak lanjut, dan guru pencatat.
 */
public final class LaporanPerilakuCetak extends LaporanTabelCetak {

    private static final String[] KOLOM = {"No", "Tanggal", "NIS", "Nama siswa",
        "Kelas", "Status", "Jenis perilaku", "Deskripsi", "Tindak lanjut", "Guru"};
    private static final double[] BOBOT = {0.04, 0.085, 0.07, 0.14, 0.06, 0.08,
        0.115, 0.20, 0.12, 0.09};
    private static final boolean[] TENGAH = {true, true, true, false, true, true,
        false, false, false, false};

    public LaporanPerilakuCetak(List<CatatanPerilaku> data, String periode, String kelas,
            String kategori, String dicetakOleh) {
        super("LAPORAN PERILAKU SISWA", info(data, periode, kelas, kategori, dicetakOleh),
                KOLOM, BOBOT, TENGAH, baris(data));
    }

    private static List<String> info(List<CatatanPerilaku> data, String periode,
            String kelas, String kategori, String dicetakOleh) {
        int positif = 0;
        for (CatatanPerilaku c : data) {
            if ("POSITIF".equals(c.kategori())) {
                positif++;
            }
        }
        int pemantauan = data.size() - positif;
        List<String> info = new ArrayList<>();
        info.add("Kelas: " + kelas + "      Kategori: " + kategori
                + "      Periode: " + periode);
        info.add("Jumlah catatan: " + data.size() + " (" + positif + " positif, "
                + pemantauan + " pemantauan)"
                + (dicetakOleh == null || dicetakOleh.isBlank()
                        ? "" : "      Dicetak oleh: " + dicetakOleh));
        return info;
    }

    private static List<String[]> baris(List<CatatanPerilaku> data) {
        List<String[]> hasil = new ArrayList<>();
        int nomor = 1;
        for (CatatanPerilaku c : data) {
            hasil.add(new String[]{String.valueOf(nomor++), aman(c.tanggal()),
                aman(c.nis()), aman(c.siswa()), aman(c.kelas()), aman(c.status()),
                aman(c.jenis()), aman(c.deskripsi()), aman(c.tindakLanjut()),
                aman(c.guru())});
        }
        return hasil;
    }
}
