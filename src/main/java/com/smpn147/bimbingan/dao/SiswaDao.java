package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.Siswa;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** CRUD data siswa beserta penempatan kelasnya (tb_siswa_kelas). */
public final class SiswaDao {

    private static final String SELECT_DASAR = """
            select s.id_siswa, s.nis, coalesce(s.nisn,'-') as nisn, s.nama_siswa,
                   s.jenis_kelamin::text as jk, coalesce(s.tempat_lahir,'-') as tempat_lahir,
                   s.tanggal_lahir, coalesce(s.alamat,'-') as alamat,
                   coalesce(s.no_telepon_wali,'-') as telepon, s.status_siswa::text as status,
                   coalesce(k.kode_kelas, '-') as kelas
              from public.tb_siswa s
              left join public.tb_siswa_kelas sk on sk.id_siswa = s.id_siswa and sk.status = 'AKTIF'
              left join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = sk.id_kelas_ajaran
              left join public.tb_kelas k on k.id_kelas = ka.id_kelas
            """;

    private SiswaDao() {
    }

    public static List<Siswa> cari(String kataKunci) {
        String kunci = kataKunci == null ? "" : kataKunci.trim();
        List<Siswa> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps(SELECT_DASAR + """
                 where ? = '' or s.nama_siswa ilike ? or s.nis ilike ? or coalesce(s.nisn,'') ilike ?
                 order by s.nama_siswa
                """, kunci, "%" + kunci + "%", "%" + kunci + "%", "%" + kunci + "%")) {
            list.add(petakan(r));
        }
        return list;
    }

    /** Siswa aktif pada satu kelas ajaran tertentu. */
    public static List<Siswa> perKelasAjaran(long idKelasAjaran) {
        List<Siswa> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps(SELECT_DASAR + """
                 where sk.id_kelas_ajaran = ?
                 order by s.nama_siswa
                """, idKelasAjaran)) {
            list.add(petakan(r));
        }
        return list;
    }

    public static Siswa byId(long id) {
        List<Map<String, Object>> hasil = Db.maps(SELECT_DASAR + " where s.id_siswa = ?", id);
        return hasil.isEmpty() ? null : petakan(hasil.get(0));
    }

    /** Kelas ajaran aktif milik seorang siswa (0 bila belum ditempatkan). */
    public static long kelasAjaranAktif(long idSiswa) {
        return Db.count("""
                select id_kelas_ajaran from public.tb_siswa_kelas
                 where id_siswa = ? and status = 'AKTIF' limit 1
                """, idSiswa);
    }

    public static long jumlah() {
        return Db.count("select count(*) from public.tb_siswa");
    }

    /**
     * Simpan siswa baru sekaligus menempatkannya pada kelas ajaran terpilih.
     * Penempatan berstatus AKTIF (satu penempatan aktif per siswa).
     */
    public static long simpan(String nis, String nisn, String nama, String jenisKelamin,
                              String tempatLahir, LocalDate tanggalLahir, String alamat,
                              String noTeleponWali, String status, Long idKelasAjaran) {
        return Db.withTransactionGet(con -> {
            long id = insertSiswa(con, nis, nisn, nama, jenisKelamin, tempatLahir,
                    tanggalLahir, alamat, noTeleponWali, status);
            if (idKelasAjaran != null && idKelasAjaran > 0) {
                try (PreparedStatement ps = con.prepareStatement("""
                        insert into public.tb_siswa_kelas (id_siswa, id_kelas_ajaran, tanggal_masuk, status)
                        values (?, ?, current_date, 'AKTIF')
                        """)) {
                    ps.setLong(1, id);
                    ps.setLong(2, idKelasAjaran);
                    ps.executeUpdate();
                }
            }
            return id;
        });
    }

    /** Ubah data siswa; bila kelas berubah, penempatan lama ditutup (PINDAH). */
    public static void ubah(long idSiswa, String nis, String nisn, String nama, String jenisKelamin,
                            String tempatLahir, LocalDate tanggalLahir, String alamat,
                            String noTeleponWali, String status, Long idKelasAjaran) {
        Db.withTransaction(con -> {
            try (PreparedStatement ps = con.prepareStatement("""
                    update public.tb_siswa
                       set nis = ?, nisn = ?, nama_siswa = ?, jenis_kelamin = ?::public.jenis_kelamin,
                           tempat_lahir = ?, tanggal_lahir = ?, alamat = ?, no_telepon_wali = ?,
                           status_siswa = ?::public.status_siswa
                     where id_siswa = ?
                    """)) {
                ps.setString(1, nis.trim());
                ps.setString(2, GuruDao.kosongJadiNull(nisn));
                ps.setString(3, nama.trim());
                ps.setString(4, jenisKelamin);
                ps.setString(5, GuruDao.kosongJadiNull(tempatLahir));
                ps.setDate(6, tanggalLahir == null ? null : Date.valueOf(tanggalLahir));
                ps.setString(7, GuruDao.kosongJadiNull(alamat));
                ps.setString(8, GuruDao.kosongJadiNull(noTeleponWali));
                ps.setString(9, status);
                ps.setLong(10, idSiswa);
                ps.executeUpdate();
            }

            long kelasSekarang = 0;
            try (PreparedStatement ps = con.prepareStatement("""
                    select id_kelas_ajaran from public.tb_siswa_kelas
                     where id_siswa = ? and status = 'AKTIF' limit 1
                    """)) {
                ps.setLong(1, idSiswa);
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        kelasSekarang = rs.getLong(1);
                    }
                }
            }

            if (idKelasAjaran != null && idKelasAjaran > 0 && idKelasAjaran != kelasSekarang) {
                try (PreparedStatement ps = con.prepareStatement("""
                        update public.tb_siswa_kelas set status = 'PINDAH'
                         where id_siswa = ? and status = 'AKTIF'
                        """)) {
                    ps.setLong(1, idSiswa);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement("""
                        insert into public.tb_siswa_kelas (id_siswa, id_kelas_ajaran, tanggal_masuk, status)
                        values (?, ?, current_date, 'AKTIF')
                        """)) {
                    ps.setLong(1, idSiswa);
                    ps.setLong(2, idKelasAjaran);
                    ps.executeUpdate();
                }
            }
        });
    }

    /** Hapus siswa beserta riwayat penempatan kelasnya. */
    public static void hapus(long idSiswa) {
        Db.withTransaction(con -> {
            try (PreparedStatement ps = con.prepareStatement(
                    "delete from public.tb_siswa_kelas where id_siswa = ?")) {
                ps.setLong(1, idSiswa);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "delete from public.tb_siswa where id_siswa = ?")) {
                ps.setLong(1, idSiswa);
                ps.executeUpdate();
            }
        });
    }

    private static long insertSiswa(Connection con, String nis, String nisn, String nama,
                                    String jenisKelamin, String tempatLahir, LocalDate tanggalLahir,
                                    String alamat, String noTeleponWali, String status)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                insert into public.tb_siswa (nis, nisn, nama_siswa, jenis_kelamin, tempat_lahir,
                                             tanggal_lahir, alamat, no_telepon_wali, status_siswa)
                values (?, ?, ?, ?::public.jenis_kelamin, ?, ?, ?, ?, ?::public.status_siswa)
                returning id_siswa
                """)) {
            ps.setString(1, nis.trim());
            ps.setString(2, GuruDao.kosongJadiNull(nisn));
            ps.setString(3, nama.trim());
            ps.setString(4, jenisKelamin);
            ps.setString(5, GuruDao.kosongJadiNull(tempatLahir));
            ps.setDate(6, tanggalLahir == null ? null : Date.valueOf(tanggalLahir));
            ps.setString(7, GuruDao.kosongJadiNull(alamat));
            ps.setString(8, GuruDao.kosongJadiNull(noTeleponWali));
            ps.setString(9, status);
            try (var rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static Siswa petakan(Map<String, Object> r) {
        Object tgl = r.get("tanggal_lahir");
        LocalDate tanggal = tgl instanceof java.sql.Date d ? d.toLocalDate() : null;
        return new Siswa(
                ReferensiDao.angka(r.get("id_siswa")),
                (String) r.get("nis"),
                (String) r.get("nisn"),
                (String) r.get("nama_siswa"),
                r.get("jk") == null ? "L" : (String) r.get("jk"),
                (String) r.get("tempat_lahir"),
                tanggal,
                (String) r.get("alamat"),
                (String) r.get("telepon"),
                (String) r.get("status"),
                (String) r.get("kelas"));
    }
}
