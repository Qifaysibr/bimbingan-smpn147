package com.smpn147.bimbingan.report;

import com.smpn147.bimbingan.model.Models.HasilSosiometri;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Laporan resmi rekap sosiometri: jumlah dipilih setiap siswa pada satu
 * kegiatan, diurutkan dari yang paling banyak dipilih.
 */
public final class LaporanSosiometriCetak extends LaporanTabelCetak {

    private static final DateTimeFormatter TANGGAL_PANJANG =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"));

    private static final String[] KOLOM = {"No", "NIS", "Nama siswa", "Kelas",
        "Kriteria", "Jumlah dipilih"};
    private static final double[] BOBOT = {0.06, 0.12, 0.32, 0.10, 0.28, 0.12};
    private static final boolean[] TENGAH = {true, true, false, true, false, true};

    public LaporanSosiometriCetak(KegiatanSosiometri kegiatan,
            List<HasilSosiometri> hasil, String dicetakOleh) {
        super("LAPORAN REKAP SOSIOMETRI", info(kegiatan, hasil, dicetakOleh),
                KOLOM, BOBOT, TENGAH, baris(hasil));
    }

    private static List<String> info(KegiatanSosiometri kegiatan,
            List<HasilSosiometri> hasil, String dicetakOleh) {
        List<String> info = new ArrayList<>();
        String tanggal = tanggal(kegiatan.tanggal());
        info.add("Kegiatan: " + aman(kegiatan.nama()) + "      Kelas: "
                + aman(kegiatan.kelas()) + "      Tanggal: " + tanggal);
        info.add("Pertanyaan: " + aman(kegiatan.pertanyaan()));
        info.add("Jumlah peserta: " + hasil.size()
                + (dicetakOleh == null || dicetakOleh.isBlank()
                        ? "" : "      Dicetak oleh: " + dicetakOleh));
        return info;
    }

    private static List<String[]> baris(List<HasilSosiometri> hasil) {
        List<String[]> baris = new ArrayList<>();
        int nomor = 1;
        for (HasilSosiometri h : hasil) {
            baris.add(new String[]{String.valueOf(nomor++), aman(h.nis()),
                aman(h.nama()), aman(h.kelas()), aman(h.kriteria()),
                String.valueOf(h.jumlahDipilih())});
        }
        return baris;
    }

    private static String tanggal(String teks) {
        if (teks == null || teks.isBlank() || "-".equals(teks)) {
            return "-";
        }
        try {
            return LocalDate.parse(teks).format(TANGGAL_PANJANG);
        } catch (DateTimeParseException e) {
            return teks;
        }
    }
}
