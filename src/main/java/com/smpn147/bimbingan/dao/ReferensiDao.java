package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.JenisBimbingan;
import com.smpn147.bimbingan.model.Models.Kelas;
import com.smpn147.bimbingan.model.Models.KelasAjaran;
import com.smpn147.bimbingan.model.Models.StatusPerilaku;
import com.smpn147.bimbingan.model.Models.TahunAjaran;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Data referensi: tahun ajaran, kelas, status perilaku, jenis bimbingan. */
public final class ReferensiDao {

    private ReferensiDao() {
    }

    public static List<TahunAjaran> tahunAjaran() {
        List<TahunAjaran> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select id_tahun_ajaran, tahun_mulai, tahun_selesai, semester::text as semester, status_aktif
                  from public.tb_tahun_ajaran
                 order by tahun_mulai desc, semester desc
                """)) {
            list.add(new TahunAjaran(
                    angka(r.get("id_tahun_ajaran")),
                    (int) angka(r.get("tahun_mulai")),
                    (int) angka(r.get("tahun_selesai")),
                    (String) r.get("semester"),
                    Boolean.TRUE.equals(r.get("status_aktif"))));
        }
        return list;
    }

    /** Tahun ajaran dengan status_aktif = true; bila tidak ada, dipakai yang terbaru. */
    public static TahunAjaran tahunAjaranAktif() {
        List<Map<String, Object>> hasil = Db.maps("""
                select id_tahun_ajaran, tahun_mulai, tahun_selesai, semester::text as semester, status_aktif
                  from public.tb_tahun_ajaran
                 order by status_aktif desc, tahun_mulai desc, semester desc
                 limit 1
                """);
        if (hasil.isEmpty()) {
            return null;
        }
        Map<String, Object> r = hasil.get(0);
        return new TahunAjaran(
                angka(r.get("id_tahun_ajaran")),
                (int) angka(r.get("tahun_mulai")),
                (int) angka(r.get("tahun_selesai")),
                (String) r.get("semester"),
                Boolean.TRUE.equals(r.get("status_aktif")));
    }

    public static List<StatusPerilaku> statusPerilaku() {
        return statusPerilaku(false);
    }

    /** Daftar status perilaku; {@code termasukNonaktif} untuk halaman master. */
    public static List<StatusPerilaku> statusPerilaku(boolean termasukNonaktif) {
        List<StatusPerilaku> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select id_status, kode_status, nama_status, kategori::text as kategori,
                       coalesce(deskripsi,'') as deskripsi, status_aktif
                  from public.tb_status_perilaku
                 where ? or status_aktif = true
                 order by kode_status
                """, termasukNonaktif)) {
            list.add(new StatusPerilaku(
                    angka(r.get("id_status")),
                    (String) r.get("kode_status"),
                    (String) r.get("nama_status"),
                    (String) r.get("kategori"),
                    (String) r.get("deskripsi"),
                    Boolean.TRUE.equals(r.get("status_aktif"))));
        }
        return list;
    }

    public static long simpanStatus(String kode, String nama, String kategori, String deskripsi,
            boolean aktif) {
        return Db.insert("""
                insert into public.tb_status_perilaku
                    (kode_status, nama_status, kategori, deskripsi, status_aktif)
                values (?, ?, ?::public.kategori_perilaku, ?, ?)
                returning id_status
                """, kode.trim(), nama.trim(), kategori, GuruDao.kosongJadiNull(deskripsi), aktif);
    }

    public static void ubahStatus(long id, String kode, String nama, String kategori,
            String deskripsi, boolean aktif) {
        Db.exec("""
                update public.tb_status_perilaku
                   set kode_status = ?, nama_status = ?, kategori = ?::public.kategori_perilaku,
                       deskripsi = ?, status_aktif = ?
                 where id_status = ?
                """, kode.trim(), nama.trim(), kategori, GuruDao.kosongJadiNull(deskripsi), aktif, id);
    }

    public static void hapusStatus(long id) {
        Db.exec("delete from public.tb_status_perilaku where id_status = ?", id);
    }

    public static long pemakaianStatus(long idStatus) {
        return Db.count("""
                select (select count(*) from public.tb_catatan_perilaku where id_status = ?)
                     + (select count(*) from public.tb_status_siswa where id_status = ?)
                """, idStatus, idStatus);
    }

    public static List<JenisBimbingan> jenisBimbingan() {
        List<JenisBimbingan> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select id_jenis_bimbingan, nama_jenis
                  from public.tb_jenis_bimbingan
                 where status_aktif = true
                 order by nama_jenis
                """)) {
            list.add(new JenisBimbingan(
                    angka(r.get("id_jenis_bimbingan")),
                    (String) r.get("nama_jenis")));
        }
        return list;
    }

    /** Daftar kelas beserta wali kelas dan tahun ajaran (tampilan master kelas). */
    public static List<Kelas> kelas() {
        List<Kelas> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select k.id_kelas, k.kode_kelas, k.nama_kelas, k.tingkat::text as tingkat,
                       coalesce(g.nama_guru, '-') as wali,
                       ka.id_tahun_ajaran,
                       t.tahun_mulai, t.tahun_selesai, t.semester::text as semester
                  from public.tb_kelas k
                  left join public.tb_kelas_ajaran ka on ka.id_kelas = k.id_kelas
                  left join public.tb_guru g on g.id_guru = ka.id_wali_kelas
                  left join public.tb_tahun_ajaran t on t.id_tahun_ajaran = ka.id_tahun_ajaran
                 order by k.kode_kelas
                """)) {
            String tahun = r.get("tahun_mulai") == null ? "-"
                    : r.get("tahun_mulai") + "/" + r.get("tahun_selesai") + " " + r.get("semester");
            list.add(new Kelas(
                    angka(r.get("id_kelas")),
                    (String) r.get("kode_kelas"),
                    (String) r.get("nama_kelas"),
                    (String) r.get("tingkat"),
                    (String) r.get("wali"),
                    tahun));
        }
        return list;
    }

    /** Penempatan kelas pada satu tahun ajaran (untuk combo kelas siswa). */
    public static List<KelasAjaran> kelasAjaran(long idTahunAjaran) {
        List<KelasAjaran> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select ka.id_kelas_ajaran, k.kode_kelas, k.nama_kelas,
                       t.tahun_mulai || '/' || t.tahun_selesai || ' ' || t.semester::text as tahun
                  from public.tb_kelas_ajaran ka
                  join public.tb_kelas k on k.id_kelas = ka.id_kelas
                  join public.tb_tahun_ajaran t on t.id_tahun_ajaran = ka.id_tahun_ajaran
                 where ka.id_tahun_ajaran = ?
                 order by k.kode_kelas
                """, idTahunAjaran)) {
            list.add(new KelasAjaran(
                    angka(r.get("id_kelas_ajaran")),
                    (String) r.get("kode_kelas"),
                    (String) r.get("nama_kelas"),
                    (String) r.get("tahun")));
        }
        return list;
    }

    /**
     * Buat (atau aktifkan) tahun ajaran tahunMulai/tahunMulai+1 semester tertentu
     * dan jadikan satu-satunya yang aktif. Mengembalikan id-nya.
     */
    public static long aktifkanTahunAjaran(int tahunMulai, String semester) {
        return Db.withTransactionGet(con -> {
            try (var ps = con.prepareStatement(
                    "update public.tb_tahun_ajaran set status_aktif = false where status_aktif")) {
                ps.executeUpdate();
            }
            try (var ps = con.prepareStatement("""
                    insert into public.tb_tahun_ajaran (tahun_mulai, tahun_selesai, semester, status_aktif)
                    values (?, ?, ?::public.semester_ajaran, true)
                    on conflict (tahun_mulai, tahun_selesai, semester)
                    do update set status_aktif = true
                    returning id_tahun_ajaran
                    """)) {
                ps.setInt(1, tahunMulai);
                ps.setInt(2, tahunMulai + 1);
                ps.setString(3, semester);
                try (var rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        });
    }

    static long angka(Object nilai) {
        return nilai instanceof Number n ? n.longValue() : 0L;
    }

    static String teks(Object nilai) {
        return nilai == null ? null : nilai.toString();
    }
}
