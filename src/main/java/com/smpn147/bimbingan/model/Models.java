package com.smpn147.bimbingan.model;

import java.time.LocalDate;

/** Kumpulan record model data aplikasi (pemetaan baris database ke objek Java). */
public final class Models {

    private Models() {
    }

    public record Guru(long id, String nip, String nama, String jenisKelamin,
                       String noTelepon, String jabatan, String status) {

        @Override
        public String toString() {
            return nama;
        }
    }

    public record Kelas(long id, String kode, String nama, String tingkat,
                        String waliKelas, String tahunAjaran) {

        @Override
        public String toString() {
            return kode + " - " + nama;
        }
    }

    public record TahunAjaran(long id, int mulai, int selesai, String semester, boolean aktif) {

        public String label() {
            return mulai + "/" + selesai + " " + semester;
        }

        @Override
        public String toString() {
            return label();
        }
    }

    public record Siswa(long id, String nis, String nisn, String nama, String jenisKelamin,
                        String tempatLahir, LocalDate tanggalLahir, String alamat,
                        String noTeleponWali, String status, String kelas) {

        @Override
        public String toString() {
            return nama;
        }
    }

    public record StatusPerilaku(long id, String kode, String nama, String kategori,
                                String deskripsi, boolean aktif) {

        @Override
        public String toString() {
            return nama;
        }
    }

    public record JenisBimbingan(long id, String nama) {

        @Override
        public String toString() {
            return nama;
        }
    }

    public record CatatanPerilaku(long id, String tanggal, String nis, String siswa,
                                  String kelas, String status, String kategori,
                                  String jenis, String deskripsi, String tindakLanjut,
                                  String guru) {
    }

    public record Bimbingan(long id, String no, String tanggal, String nis, String siswa,
                            String kelas, String jenis, String guru, String tujuan,
                            String catatan, String hasil, String tindakLanjut) {
    }

    public record KegiatanSosiometri(long id, String nama, String kelas, String guru,
                                     String tanggal, String status, String pertanyaan,
                                     int maksimalPilihan, String kriteria) {
    }

    public record HasilSosiometri(String nis, String nama, String kelas, String kriteria,
                                  long jumlahDipilih) {
    }

    /** Pertanyaan aktif pada satu kegiatan sosiometri beserta batas pilihan. */
    public record PertanyaanSosiometri(long id, String kriteria, String pertanyaan, int maksimal) {

        @Override
        public String toString() {
            return pertanyaan;
        }
    }

    /** Siswa peserta kegiatan: calon pemilih sekaligus calon yang dipilih. */
    public record PesertaSosiometri(long id, String nis, String nama) {

        @Override
        public String toString() {
            return nama + " (" + nis + ")";
        }
    }

    /** Satu vote: seorang siswa memilih teman pada kegiatan sosiometri. */
    public record VoteSosiometri(long id, long idPemilih, String pemilih, String dipilih,
                                 String alasan, String waktu) {
    }

    /** Pengguna yang sedang login (gabungan tb_akun + tb_user + tb_guru). */
    public record Pengguna(String idAkun, String username, String role, String namaGuru,
                           long idGuru) {

        public boolean admin() {
            return "ADMIN".equals(role);
        }

        public boolean guruBk() {
            return "GURU_BK".equals(role);
        }

        public boolean waliKelas() {
            return "WALI_KELAS".equals(role);
        }

        public String labelRole() {
            return switch (role) {
                case "ADMIN" -> "Administrator";
                case "GURU_BK" -> "Guru BK";
                case "WALI_KELAS" -> "Wali Kelas";
                default -> role;
            };
        }
    }

    /** Penempatan kelas pada tahun ajaran tertentu (untuk combo kelas). */
    public record KelasAjaran(long id, String kodeKelas, String namaKelas, String tahun) {

        @Override
        public String toString() {
            return kodeKelas + " (" + tahun + ")";
        }
    }
}
