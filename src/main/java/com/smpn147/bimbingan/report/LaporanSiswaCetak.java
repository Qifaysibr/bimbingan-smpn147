package com.smpn147.bimbingan.report;

import com.smpn147.bimbingan.model.Models.Siswa;
import java.util.ArrayList;
import java.util.List;

/** Laporan resmi data siswa: identitas, kelas, status, dan kontak wali. */
public final class LaporanSiswaCetak extends LaporanTabelCetak {

    private static final String[] KOLOM = {"No", "NIS", "NISN", "Nama siswa", "JK",
        "Kelas", "Status", "No. telepon wali", "Alamat"};
    private static final double[] BOBOT = {0.04, 0.09, 0.09, 0.22, 0.04, 0.07,
        0.08, 0.12, 0.25};
    private static final boolean[] TENGAH = {true, true, true, false, true, true,
        true, false, false};

    public LaporanSiswaCetak(List<Siswa> data, String kelas, String kataKunci,
            String dicetakOleh) {
        super("LAPORAN DATA SISWA", info(data, kelas, kataKunci, dicetakOleh),
                KOLOM, BOBOT, TENGAH, baris(data));
    }

    private static List<String> info(List<Siswa> data, String kelas, String kataKunci,
            String dicetakOleh) {
        List<String> info = new ArrayList<>();
        String kunci = kataKunci == null || kataKunci.isBlank()
                ? "semua" : "\"" + kataKunci.trim() + "\"";
        info.add("Kelas: " + kelas + "      Pencarian: " + kunci);
        int aktif = 0;
        for (Siswa s : data) {
            if ("AKTIF".equals(s.status())) {
                aktif++;
            }
        }
        info.add("Jumlah siswa: " + data.size() + " (" + aktif + " aktif, "
                + (data.size() - aktif) + " pindah/lulus)"
                + (dicetakOleh == null || dicetakOleh.isBlank()
                        ? "" : "      Dicetak oleh: " + dicetakOleh));
        return info;
    }

    private static List<String[]> baris(List<Siswa> data) {
        List<String[]> hasil = new ArrayList<>();
        int nomor = 1;
        for (Siswa s : data) {
            hasil.add(new String[]{String.valueOf(nomor++), aman(s.nis()),
                aman(s.nisn()), aman(s.nama()), aman(s.jenisKelamin()), aman(s.kelas()),
                aman(s.status()), aman(s.noTeleponWali()), aman(s.alamat())});
        }
        return hasil;
    }
}
