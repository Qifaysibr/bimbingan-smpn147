package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.Kelas;
import java.sql.PreparedStatement;
import java.util.List;

/** CRUD master kelas + penempatan wali kelas per tahun ajaran. */
public final class KelasDao {

    private KelasDao() {
    }

    public static List<Kelas> cari(String kataKunci) {
        String kunci = kataKunci == null ? "" : kataKunci.trim();
        return Db.maps("""
                select k.id_kelas, k.kode_kelas, k.nama_kelas, k.tingkat::text as tingkat,
                       coalesce(g.nama_guru, '-') as wali,
                       case when t.tahun_mulai is null then '-'
                            else t.tahun_mulai || '/' || t.tahun_selesai || ' ' || t.semester::text end as tahun,
                       ka.id_tahun_ajaran, ka.id_wali_kelas
                  from public.tb_kelas k
                  left join public.tb_kelas_ajaran ka on ka.id_kelas = k.id_kelas
                  left join public.tb_guru g on g.id_guru = ka.id_wali_kelas
                  left join public.tb_tahun_ajaran t on t.id_tahun_ajaran = ka.id_tahun_ajaran
                 where ? = '' or k.kode_kelas ilike ? or k.nama_kelas ilike ?
                 order by k.kode_kelas
                """, kunci, "%" + kunci + "%", "%" + kunci + "%").stream()
                .map(r -> new Kelas(
                        ReferensiDao.angka(r.get("id_kelas")),
                        (String) r.get("kode_kelas"),
                        (String) r.get("nama_kelas"),
                        (String) r.get("tingkat"),
                        (String) r.get("wali"),
                        (String) r.get("tahun")))
                .toList();
    }

    public static long jumlah() {
        return Db.count("select count(*) from public.tb_kelas");
    }

    public static long siswaDiKelas(long idKelas) {
        return Db.count("""
                select count(*)
                  from public.tb_siswa_kelas sk
                  join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = sk.id_kelas_ajaran
                 where ka.id_kelas = ? and sk.status = 'AKTIF'
                """, idKelas);
    }

    public static long simpan(String kode, String nama, String tingkat, Long idWaliKelas,
                              long idTahunAjaran) {
        return Db.withTransactionGet(con -> {
            long idKelas;
            try (PreparedStatement ps = con.prepareStatement("""
                    insert into public.tb_kelas (kode_kelas, nama_kelas, tingkat)
                    values (?, ?, ?::public.tingkat_kelas)
                    returning id_kelas
                    """)) {
                ps.setString(1, kode.trim());
                ps.setString(2, nama.trim());
                ps.setString(3, tingkat);
                try (var rs = ps.executeQuery()) {
                    rs.next();
                    idKelas = rs.getLong(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement("""
                    insert into public.tb_kelas_ajaran (id_kelas, id_tahun_ajaran, id_wali_kelas)
                    values (?, ?, ?)
                    """)) {
                ps.setLong(1, idKelas);
                ps.setLong(2, idTahunAjaran);
                if (idWaliKelas == null || idWaliKelas <= 0) {
                    ps.setNull(3, java.sql.Types.BIGINT);
                } else {
                    ps.setLong(3, idWaliKelas);
                }
                ps.executeUpdate();
            }
            return idKelas;
        });
    }

    public static void ubah(long idKelas, String kode, String nama, String tingkat,
                            Long idWaliKelas, long idTahunAjaran) {
        Db.withTransaction(con -> {
            try (PreparedStatement ps = con.prepareStatement("""
                    update public.tb_kelas
                       set kode_kelas = ?, nama_kelas = ?, tingkat = ?::public.tingkat_kelas
                     where id_kelas = ?
                    """)) {
                ps.setString(1, kode.trim());
                ps.setString(2, nama.trim());
                ps.setString(3, tingkat);
                ps.setLong(4, idKelas);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement("""
                    update public.tb_kelas_ajaran
                       set id_wali_kelas = ?
                     where id_kelas = ? and id_tahun_ajaran = ?
                    """)) {
                if (idWaliKelas == null || idWaliKelas <= 0) {
                    ps.setNull(1, java.sql.Types.BIGINT);
                } else {
                    ps.setLong(1, idWaliKelas);
                }
                ps.setLong(2, idKelas);
                ps.setLong(3, idTahunAjaran);
                if (ps.executeUpdate() == 0) {
                    try (PreparedStatement ins = con.prepareStatement("""
                            insert into public.tb_kelas_ajaran (id_kelas, id_tahun_ajaran, id_wali_kelas)
                            values (?, ?, ?)
                            """)) {
                        ins.setLong(1, idKelas);
                        ins.setLong(2, idTahunAjaran);
                        if (idWaliKelas == null || idWaliKelas <= 0) {
                            ins.setNull(3, java.sql.Types.BIGINT);
                        } else {
                            ins.setLong(3, idWaliKelas);
                        }
                        ins.executeUpdate();
                    }
                }
            }
        });
    }

    public static void hapus(long idKelas) {
        Db.withTransaction(con -> {
            try (PreparedStatement ps = con.prepareStatement(
                    "delete from public.tb_kelas_ajaran where id_kelas = ?")) {
                ps.setLong(1, idKelas);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "delete from public.tb_kelas where id_kelas = ?")) {
                ps.setLong(1, idKelas);
                ps.executeUpdate();
            }
        });
    }
}
