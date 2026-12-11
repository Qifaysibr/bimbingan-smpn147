package com.smpn147.bimbingan.mobile.model;

import java.time.LocalDate;

/** Record data aplikasi bimbingan (baris tabel -> objek Java). */
public final class Models {
    private Models() {}

    public record Siswa(long id, String nis, String nisn, String nama, String jenisKelamin,
                        String tempatLahir, LocalDate tanggalLahir, String alamat,
                        String noTelepon, String status) {
        @Override public String toString() { return nama; }
    }

    public record Guru(long id, String nip, String nama, String jenisKelamin,
                       String telepon, String alamat) {
        @Override public String toString() { return nama; }
    }

    public record Kelas(long id, String kodeKelas, String namaKelas, int tingkat, long idWali) {
        @Override public String toString() { return namaKelas; }
    }

    public record TahunAjaran(long id, int tahunMulai, int tahunSelesai,
                              String semester, boolean aktif) {
        @Override public String toString() { return tahunMulai + "/" + tahunSelesai + " " + semester; }
    }

    public record KelasAjaran(long id, long idKelas, long idTahunAjaran, long idWali,
                              String namaKelas, String labelTahunAjaran) {
        @Override public String toString() { return namaKelas + " — " + labelTahunAjaran; }
    }

    public record SiswaKelas(long id, long idSiswa, long idKelasAjaran,
                             LocalDate tanggalMasuk, String status) {}

    /** id = UUID tb_akun (skema kanonik), disimpan sebagai teks. */
    public record Akun(String id, String email, long idGuru, String role) {}

    public record JenisBimbingan(long id, String nama, String deskripsi) {
        @Override public String toString() { return nama; }
    }

    public record Bimbingan(long id, long idSiswa, String namaSiswa, long idGuru, String namaGuru,
                            long idJenisBimbingan, String jenisBimbingan, LocalDate tanggal,
                            String tujuan, String catatan, String hasil,
                            String tindakLanjut, String status) {
        @Override public String toString() { return namaSiswa + " — " + tanggal; }
    }

    public record StatusPerilaku(long id, String kode, String nama, String kategori, int poin) {
        @Override public String toString() { return kode + " — " + nama; }
    }

    public record CatatanPerilaku(long id, long idSiswa, String namaSiswa, long idGuru,
                                  String namaGuru, long idStatus, String kodeStatus,
                                  String namaStatus, String kategori, int poin,
                                  LocalDate tanggalKejadian, String deskripsi, String tindakLanjut) {}

    /** Baris statistik dashboard. */
    public record Statistik(long totalSiswa, long totalGuru, long totalKelas,
                            long bimbinganBulanIni, long catatanBulanIni,
                            long siswaPerluPerhatian) {}

    /** Baris rekap poin perilaku per siswa. */
    public record RekapPerilaku(long idSiswa, String nama, long jumlah, int poin) {}
}
