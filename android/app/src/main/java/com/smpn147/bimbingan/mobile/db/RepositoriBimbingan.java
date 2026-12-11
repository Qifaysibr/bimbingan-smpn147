package com.smpn147.bimbingan.mobile.db;

import com.smpn147.bimbingan.mobile.model.Models.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Akses data: bimbingan, jenis bimbingan, perilaku, laporan, statistik.
 * SQL disesuaikan dengan skema KANONIK (sql/01_schema.sql): kolom
 * tanggal_bimbingan/tujuan_bimbingan/..., nama_jenis, kode_status/nama_status,
 * dan tb_status_perilaku tidak punya kolom poin (diturunkan dari kategori).
 */
public final class RepositoriBimbingan {
    private RepositoriBimbingan() {}

    /** Skema kanonik tidak menyimpan poin; POSITIF = +5, PEMANTAUAN = -5. */
    private static final String POIN =
            "case sp.kategori when 'POSITIF' then 5 else -5 end";

    // ---------- Jenis bimbingan ----------------------------------------

    public static List<JenisBimbingan> daftarJenisBimbingan() throws Exception {
        return Db.query("""
                select j.id_jenis_bimbingan, j.nama_jenis as nama,
                       coalesce(j.deskripsi,'') as deskripsi
                  from public.tb_jenis_bimbingan j
                 where j.status_aktif
                 order by j.nama_jenis
                """, rs -> new JenisBimbingan(rs.getLong(1), rs.getString(2), rs.getString(3)));
    }

    // ---------- Bimbingan ----------------------------------------------

    private static final String KOLOM_BIM = """
            b.id_bimbingan, b.id_siswa, s.nama_siswa,
            b.id_guru, coalesce(g.nama_guru,'-') as nama_guru,
            b.id_jenis_bimbingan, coalesce(j.nama_jenis,'-') as jenis_bimbingan,
            b.tanggal_bimbingan as tanggal,
            coalesce(b.tujuan_bimbingan,'') as tujuan, coalesce(b.catatan_bimbingan,'') as catatan,
            coalesce(b.hasil_bimbingan,'') as hasil, coalesce(b.tindak_lanjut,'') as tindak_lanjut,
            ''::text as status
            """;

    private static final String JOIN_BIM = """
              join public.tb_siswa s on s.id_siswa = b.id_siswa
              left join public.tb_guru g on g.id_guru = b.id_guru
              left join public.tb_jenis_bimbingan j on j.id_jenis_bimbingan = b.id_jenis_bimbingan
            """;

    private static Bimbingan petakan(java.sql.ResultSet rs) throws Exception {
        // Android tidak punya java.sql.Date#toLocalDate(); baca sebagai teks ISO.
        String tgl = rs.getString("tanggal");
        return new Bimbingan(
                rs.getLong("id_bimbingan"), rs.getLong("id_siswa"), rs.getString("nama_siswa"),
                rs.getLong("id_guru"), rs.getString("nama_guru"),
                rs.getLong("id_jenis_bimbingan"), rs.getString("jenis_bimbingan"),
                tgl == null ? null : LocalDate.parse(tgl),
                rs.getString("tujuan"), rs.getString("catatan"),
                rs.getString("hasil"), rs.getString("tindak_lanjut"), rs.getString("status"));
    }

    /** Pencarian bimbingan; filter opsional per siswa/guru. idSiswa/idGuru <= 0 = semua. */
    public static List<Bimbingan> daftarBimbingan(String kataKunci, long idSiswa, long idGuru) throws Exception {
        StringBuilder sql = new StringBuilder("select " + KOLOM_BIM + """
                  from public.tb_bimbingan b
                """ + JOIN_BIM + """
                 where 1 = 1
                """);
        var params = new java.util.ArrayList<Object>();
        if (kataKunci != null && !kataKunci.isBlank()) {
            sql.append("""
                     and (s.nama_siswa ilike ? or coalesce(b.catatan_bimbingan,'') ilike ?
                          or coalesce(b.tujuan_bimbingan,'') ilike ?)
                    """);
            String pola = "%" + kataKunci.trim() + "%";
            params.add(pola); params.add(pola); params.add(pola);
        }
        if (idSiswa > 0) { sql.append(" and b.id_siswa = ? "); params.add(idSiswa); }
        if (idGuru > 0)  { sql.append(" and b.id_guru = ? ");  params.add(idGuru); }
        sql.append(" order by b.tanggal_bimbingan desc, b.id_bimbingan desc limit 300");
        return Db.query(sql.toString(), RepositoriBimbingan::petakan, params.toArray());
    }

    public static Bimbingan bimbinganById(long id) throws Exception {
        return Db.satu("select " + KOLOM_BIM + """
                  from public.tb_bimbingan b
                """ + JOIN_BIM + """
                 where b.id_bimbingan = ?
                """, RepositoriBimbingan::petakan, id);
    }

    public static long simpanBimbingan(long idSiswa, long idGuru, long idJenis,
                                       LocalDate tanggal, String tujuan, String catatan,
                                       String hasil, String tindakLanjut) throws Exception {
        return Db.sisipKembalikanId("""
                insert into public.tb_bimbingan
                    (no_bimbingan, id_siswa, id_guru, id_jenis_bimbingan, tanggal_bimbingan,
                     tujuan_bimbingan, catatan_bimbingan, hasil_bimbingan, tindak_lanjut)
                values (
                    'BIM-' || to_char(now(), 'YYYYMMDDHH24MISS') || '-' || floor(random()*10000)::int,
                    ?, ?, ?, ?, nullif(?, ''), nullif(?, ''), nullif(?, ''), nullif(?, ''))
                returning id_bimbingan
                """, idSiswa, idGuru > 0 ? idGuru : null, idJenis > 0 ? idJenis : null, tanggal,
                tujuan, catatan, hasil, tindakLanjut);
    }

    public static int ubahBimbingan(long id, LocalDate tanggal, String tujuan, String catatan,
                                    String hasil, String tindakLanjut) throws Exception {
        return Db.perbarui("""
                update public.tb_bimbingan
                   set tanggal_bimbingan = ?, tujuan_bimbingan = nullif(?, ''),
                       catatan_bimbingan = nullif(?, ''), hasil_bimbingan = nullif(?, ''),
                       tindak_lanjut = nullif(?, ''), updated_at = now()
                 where id_bimbingan = ?
                """, tanggal, tujuan, catatan, hasil, tindakLanjut, id);
    }

    public static int hapusBimbingan(long id) throws Exception {
        return Db.perbarui("delete from public.tb_bimbingan where id_bimbingan = ?", id);
    }

    // ---------- Perilaku -----------------------------------------------

    private static final String KOLOM_CATATAN = """
            c.id_catatan, c.id_siswa, s.nama_siswa,
            c.id_guru, coalesce(g.nama_guru,'-') as nama_guru,
            c.id_status, sp.kode_status as kode, sp.nama_status,
            sp.kategori::text, """ + POIN + """
             as poin,
            c.tanggal_kejadian, c.deskripsi, coalesce(c.tindak_lanjut,'') as tindak_lanjut
            """;

    private static final String JOIN_CATATAN = """
              join public.tb_siswa s on s.id_siswa = c.id_siswa
              left join public.tb_guru g on g.id_guru = c.id_guru
              join public.tb_status_perilaku sp on sp.id_status = c.id_status
            """;

    private static CatatanPerilaku petakanCatatan(java.sql.ResultSet rs) throws Exception {
        String tgl = rs.getString("tanggal_kejadian");
        return new CatatanPerilaku(
                rs.getLong("id_catatan"), rs.getLong("id_siswa"), rs.getString("nama_siswa"),
                rs.getLong("id_guru"), rs.getString("nama_guru"), rs.getLong("id_status"),
                rs.getString("kode"), rs.getString("nama_status"), rs.getString("kategori"),
                rs.getInt("poin"), tgl == null ? null : LocalDate.parse(tgl),
                rs.getString("deskripsi"),
                rs.getString("tindak_lanjut"));
    }

    public static List<CatatanPerilaku> daftarCatatan(long idSiswa, long idKelasAjaran) throws Exception {
        StringBuilder sql = new StringBuilder("select " + KOLOM_CATATAN + """
                  from public.tb_catatan_perilaku c
                """ + JOIN_CATATAN);
        var params = new java.util.ArrayList<Object>();
        if (idSiswa > 0) {
            sql.append(" where c.id_siswa = ? ");
            params.add(idSiswa);
        } else if (idKelasAjaran > 0) {
            sql.append("""
                    where c.id_siswa in (
                        select sk.id_siswa from public.tb_siswa_kelas sk
                         where sk.id_kelas_ajaran = ? and sk.status = 'AKTIF')
                    """);
            params.add(idKelasAjaran);
        }
        sql.append(" order by c.tanggal_kejadian desc, c.id_catatan desc limit 300");
        return Db.query(sql.toString(), RepositoriBimbingan::petakanCatatan, params.toArray());
    }

    public static long simpanCatatan(long idSiswa, long idGuru, long idStatus,
                                     LocalDate tanggal, String deskripsi,
                                     String tindakLanjut) throws Exception {
        return Db.sisipKembalikanId("""
                insert into public.tb_catatan_perilaku
                    (id_siswa, id_guru, id_status, tanggal_kejadian, deskripsi, tindak_lanjut)
                values (?, ?, ?, ?, ?, nullif(?, ''))
                returning id_catatan
                """, idSiswa, idGuru > 0 ? idGuru : null, idStatus, tanggal, deskripsi, tindakLanjut);
    }

    public static int ubahCatatan(long id, LocalDate tanggal, String deskripsi,
                                  String tindakLanjut) throws Exception {
        return Db.perbarui("""
                update public.tb_catatan_perilaku
                   set tanggal_kejadian = ?, deskripsi = ?,
                       tindak_lanjut = nullif(?, ''), updated_at = now()
                 where id_catatan = ?
                """, tanggal, deskripsi, tindakLanjut, id);
    }

    public static int hapusCatatan(long id) throws Exception {
        return Db.perbarui("delete from public.tb_catatan_perilaku where id_catatan = ?", id);
    }

    /** Satu catatan perilaku berdasarkan id (untuk form ubah). */
    public static CatatanPerilaku catatanById(long id) throws Exception {
        return Db.satu("select " + KOLOM_CATATAN + """
                  from public.tb_catatan_perilaku c
                """ + JOIN_CATATAN + """
                 where c.id_catatan = ?
                """, RepositoriBimbingan::petakanCatatan, id);
    }

    // ---------- Master status perilaku ---------------------------------

    public static List<StatusPerilaku> daftarStatusPerilaku() throws Exception {
        return Db.query("""
                select sp.id_status, sp.kode_status, sp.nama_status,
                       sp.kategori::text, """ + POIN + """
                 as poin
                  from public.tb_status_perilaku sp
                 where sp.status_aktif
                 order by sp.kode_status
                """, rs -> new StatusPerilaku(rs.getLong(1), rs.getString(2),
                        rs.getString(3), rs.getString(4), rs.getInt(5)));
    }

    // ---------- Laporan ------------------------------------------------

    /** Bimbingan dalam rentang tanggal (inklusif), untuk laporan/ekspor. */
    public static List<Bimbingan> daftarBimbinganRentang(LocalDate awal, LocalDate akhir)
            throws Exception {
        return Db.query("select " + KOLOM_BIM + """
                  from public.tb_bimbingan b
                """ + JOIN_BIM + """
                 where b.tanggal_bimbingan between ? and ?
                 order by b.tanggal_bimbingan desc, b.id_bimbingan desc
                """, RepositoriBimbingan::petakan,
                awal, akhir);
    }

    /** Rekap jumlah catatan & total poin perilaku per siswa (semua kelas bila idKelasAjaran <= 0). */
    public static List<RekapPerilaku> rekapPerilaku(long idKelasAjaran) throws Exception {
        StringBuilder sql = new StringBuilder("""
                select s.id_siswa, s.nama_siswa, count(c.id_catatan) as jumlah,
                       coalesce(sum(""" + POIN + """
                ), 0) as poin
                  from public.tb_catatan_perilaku c
                  join public.tb_siswa s on s.id_siswa = c.id_siswa
                  join public.tb_status_perilaku sp on sp.id_status = c.id_status
                """);
        var params = new java.util.ArrayList<Object>();
        if (idKelasAjaran > 0) {
            sql.append("""
                  join public.tb_siswa_kelas sk on sk.id_siswa = s.id_siswa
                     and sk.id_kelas_ajaran = ? and sk.status = 'AKTIF'
                """);
            params.add(idKelasAjaran);
        }
        sql.append(" group by s.id_siswa, s.nama_siswa order by poin asc, s.nama_siswa");
        return Db.query(sql.toString(),
                rs -> new RekapPerilaku(rs.getLong(1), rs.getString(2), rs.getLong(3), rs.getInt(4)),
                params.toArray());
    }

    // ---------- Statistik dashboard ------------------------------------

    public static Statistik statistik() throws Exception {
        return Db.satu("""
                select
                    (select count(*) from public.tb_siswa where status_siswa = 'AKTIF') as total_siswa,
                    (select count(*) from public.tb_guru)                             as total_guru,
                    (select count(*) from public.tb_kelas)                            as total_kelas,
                    (select count(*) from public.tb_bimbingan
                      where tanggal_bimbingan >= date_trunc('month', current_date))   as bimbingan_bulan_ini,
                    (select count(*) from public.tb_catatan_perilaku
                      where tanggal_kejadian >= date_trunc('month', current_date))    as catatan_bulan_ini,
                    (select count(distinct c.id_siswa)
                       from public.tb_catatan_perilaku c
                       join public.tb_status_perilaku sp on sp.id_status = c.id_status
                      where sp.kategori = 'PEMANTAUAN'
                        and c.tanggal_kejadian >= current_date - 30)                  as siswa_perlu_perhatian
                """, rs -> new Statistik(rs.getLong(1), rs.getLong(2), rs.getLong(3),
                        rs.getLong(4), rs.getLong(5), rs.getLong(6)));
    }
}
