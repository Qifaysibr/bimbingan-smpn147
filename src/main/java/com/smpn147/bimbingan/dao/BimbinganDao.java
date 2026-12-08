package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.Bimbingan;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CRUD bimbingan / konseling.
 *
 * <p>Data ini bersifat rahasia: hanya Guru BK dan Administrator yang boleh
 * menampilkannya (menu Bimbingan disembunyikan untuk role Wali Kelas).</p>
 */
public final class BimbinganDao {

    private static final String SELECT = """
            select b.id_bimbingan, b.no_bimbingan, b.tanggal_bimbingan,
                   s.nis, s.nama_siswa,
                   coalesce(k.kode_kelas, '-') as kelas,
                   jb.nama_jenis, g.nama_guru,
                   coalesce(b.tujuan_bimbingan, '-') as tujuan,
                   coalesce(b.catatan_bimbingan, '-') as catatan,
                   coalesce(b.hasil_bimbingan, '-') as hasil,
                   coalesce(b.tindak_lanjut, '-') as tindak_lanjut
              from public.tb_bimbingan b
              join public.tb_siswa s on s.id_siswa = b.id_siswa
              join public.tb_guru g on g.id_guru = b.id_guru
              join public.tb_jenis_bimbingan jb on jb.id_jenis_bimbingan = b.id_jenis_bimbingan
              left join public.tb_siswa_kelas sk on sk.id_siswa = s.id_siswa and sk.status = 'AKTIF'
              left join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = sk.id_kelas_ajaran
              left join public.tb_kelas k on k.id_kelas = ka.id_kelas
            """;

    private BimbinganDao() {
    }

    public static List<Bimbingan> cari(String kata, Long idGuru) {
        StringBuilder sql = new StringBuilder(SELECT).append(" where 1 = 1");
        List<Object> args = new ArrayList<>();
        if (kata != null && !kata.isBlank()) {
            sql.append(" and (s.nama_siswa ilike ? or b.no_bimbingan ilike ?)");
            args.add("%" + kata.trim() + "%");
            args.add("%" + kata.trim() + "%");
        }
        if (idGuru != null && idGuru > 0) {
            sql.append(" and b.id_guru = ?");
            args.add(idGuru);
        }
        sql.append(" order by b.tanggal_bimbingan desc, b.no_bimbingan desc");

        List<Bimbingan> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps(sql.toString(), args.toArray())) {
            list.add(petakan(r));
        }
        return list;
    }

    public static List<Bimbingan> perSiswa(long idSiswa) {
        List<Bimbingan> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps(SELECT + """
                 where b.id_siswa = ?
                 order by b.tanggal_bimbingan desc
                """, idSiswa)) {
            list.add(petakan(r));
        }
        return list;
    }

    /** Nomor bimbingan otomatis berikutnya: BIM-YYYY-NNN. */
    public static String nomorBerikutnya() {
        long jumlah = Db.count("select count(*) + 1 from public.tb_bimbingan");
        return "BIM-" + LocalDate.now().getYear() + "-"
                + String.format("%03d", jumlah);
    }

    public static long simpan(String noBimbingan, long idSiswa, long idGuru, long idJenis,
                              LocalDate tanggal, String tujuan, String catatan, String hasil,
                              String tindakLanjut) {
        return Db.insert("""
                insert into public.tb_bimbingan
                    (no_bimbingan, id_siswa, id_guru, id_jenis_bimbingan, tanggal_bimbingan,
                     tujuan_bimbingan, catatan_bimbingan, hasil_bimbingan, tindak_lanjut)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                returning id_bimbingan
                """, noBimbingan.trim(), idSiswa, idGuru, idJenis, Date.valueOf(tanggal),
                GuruDao.kosongJadiNull(tujuan), GuruDao.kosongJadiNull(catatan),
                GuruDao.kosongJadiNull(hasil), GuruDao.kosongJadiNull(tindakLanjut));
    }

    public static void ubah(long idBimbingan, String noBimbingan, long idSiswa, long idGuru,
                            long idJenis, LocalDate tanggal, String tujuan, String catatan,
                            String hasil, String tindakLanjut) {
        Db.exec("""
                update public.tb_bimbingan
                   set no_bimbingan = ?, id_siswa = ?, id_guru = ?, id_jenis_bimbingan = ?,
                       tanggal_bimbingan = ?, tujuan_bimbingan = ?, catatan_bimbingan = ?,
                       hasil_bimbingan = ?, tindak_lanjut = ?
                 where id_bimbingan = ?
                """, noBimbingan.trim(), idSiswa, idGuru, idJenis, Date.valueOf(tanggal),
                GuruDao.kosongJadiNull(tujuan), GuruDao.kosongJadiNull(catatan),
                GuruDao.kosongJadiNull(hasil), GuruDao.kosongJadiNull(tindakLanjut), idBimbingan);
    }

    public static void hapus(long idBimbingan) {
        Db.exec("delete from public.tb_bimbingan where id_bimbingan = ?", idBimbingan);
    }

    public static long jumlahBulanIni() {
        return Db.count("""
                select count(*) from public.tb_bimbingan
                 where date_trunc('month', tanggal_bimbingan) = date_trunc('month', current_date)
                """);
    }

    private static Bimbingan petakan(Map<String, Object> r) {
        Object tgl = r.get("tanggal_bimbingan");
        return new Bimbingan(
                ReferensiDao.angka(r.get("id_bimbingan")),
                (String) r.get("no_bimbingan"),
                tgl == null ? "-" : tgl.toString(),
                (String) r.get("nis"),
                (String) r.get("nama_siswa"),
                (String) r.get("kelas"),
                (String) r.get("nama_jenis"),
                (String) r.get("nama_guru"),
                (String) r.get("tujuan"),
                (String) r.get("catatan"),
                (String) r.get("hasil"),
                (String) r.get("tindak_lanjut"));
    }
}
