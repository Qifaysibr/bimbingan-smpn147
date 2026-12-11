package com.smpn147.bimbingan.mobile.db;

import com.smpn147.bimbingan.mobile.model.Models.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Akses data: akun, siswa, kelas, tahun ajaran, penempatan, guru.
 * SQL disesuaikan dengan skema KANONIK (sql/01_schema.sql): UUID pada
 * tb_akun, role di tb_user, nama_siswa/nama_guru, enum tingkat/status.
 * Alias kolom dipakai agar record Java tidak perlu berubah.
 */
public final class Repositori {
    private Repositori() {}

    // ---------- Akun ---------------------------------------------------

    /** Login; verifikasi hash bcrypt di DB (pgcrypto). Null bila gagal. */
    public static Akun login(String email, String sandi) throws Exception {
        return Db.satu("""
                select u.id_akun::text          as id_akun,
                       a.email::text            as email,
                       coalesce(u.id_guru, 0)   as id_guru,
                       u.role::text             as role
                  from public.tb_akun a
                  join public.tb_user u on u.id_akun = a.id_akun
                 where lower(a.email) = lower(?)
                   and a.status_akun = 'AKTIF'
                   and u.status_akun = 'AKTIF'
                   and a.password_hash = crypt(?, a.password_hash)
                 limit 1
                """, rs -> new Akun(
                        rs.getString("id_akun"), rs.getString("email"),
                        rs.getLong("id_guru"), rs.getString("role")),
                email, sandi);
    }

    public static String hashSandi(String sandi) throws Exception {
        return Db.satu("select crypt(?, gen_salt('bf', 10))",
                rs -> rs.getString(1), sandi);
    }

    /** Catat waktu masuk (informasi saja, kegagalan diabaikan pemanggil). */
    public static int catatMasuk(String idAkun) throws Exception {
        return Db.perbarui(
                "update public.tb_akun set terakhir_masuk = now() where id_akun = ?::uuid", idAkun);
    }

    // ---------- Siswa --------------------------------------------------

    private static final String KOLOM_SISWA = """
            s.id_siswa, s.nis, coalesce(s.nisn,'') as nisn, s.nama_siswa as nama,
            s.jenis_kelamin::text, coalesce(s.tempat_lahir,'') as tempat_lahir, s.tanggal_lahir,
            coalesce(s.alamat,'') as alamat, coalesce(s.no_telepon_wali,'') as no_telepon,
            s.status_siswa::text as status
            """;

    private static Siswa petakanSiswa(java.sql.ResultSet rs) throws Exception {
        // Android tidak punya java.sql.Date#toLocalDate(); baca sebagai teks ISO.
        String tgl = rs.getString("tanggal_lahir");
        return new Siswa(
                rs.getLong("id_siswa"), rs.getString("nis"), rs.getString("nisn"),
                rs.getString("nama"), rs.getString("jenis_kelamin"),
                rs.getString("tempat_lahir"), tgl == null ? null : LocalDate.parse(tgl),
                rs.getString("alamat"), rs.getString("no_telepon"), rs.getString("status"));
    }

    public static List<Siswa> daftarSiswa(String kataKunci) throws Exception {
        String pola = "%" + (kataKunci == null ? "" : kataKunci.trim()) + "%";
        // NB: spasi di akhir baris text block dibuang Java — jangan tulis
        // `select """` karena akan menjadi "selects.id_siswa".
        return Db.query("select " + KOLOM_SISWA + """
                  from public.tb_siswa s
                 where s.nama_siswa ilike ? or s.nis ilike ? or coalesce(s.nisn,'') ilike ?
                 order by s.nama_siswa limit 500
                """, Repositori::petakanSiswa, pola, pola, pola);
    }

    public static Siswa siswaById(long id) throws Exception {
        return Db.satu("select " + KOLOM_SISWA + " from public.tb_siswa s where s.id_siswa = ?",
                Repositori::petakanSiswa, id);
    }

    public static long simpanSiswa(Siswa s) throws Exception {
        return Db.sisipKembalikanId("""
                insert into public.tb_siswa
                    (nis, nisn, nama_siswa, jenis_kelamin, tempat_lahir, tanggal_lahir,
                     alamat, no_telepon_wali, status_siswa)
                values (?, nullif(?, ''), ?, ?::public.jenis_kelamin, nullif(?, ''),
                        ?, nullif(?, ''), nullif(?, ''), ?::public.status_siswa)
                returning id_siswa
                """, s.nis(), s.nisn(), s.nama(), s.jenisKelamin(), s.tempatLahir(),
                s.tanggalLahir(),
                s.alamat(), s.noTelepon(), s.status());
    }

    public static int ubahSiswa(Siswa s) throws Exception {
        return Db.perbarui("""
                update public.tb_siswa
                   set nis = ?, nisn = nullif(?, ''), nama_siswa = ?,
                       jenis_kelamin = ?::public.jenis_kelamin,
                       tempat_lahir = nullif(?, ''), tanggal_lahir = ?,
                       alamat = nullif(?, ''), no_telepon_wali = nullif(?, ''),
                       status_siswa = ?::public.status_siswa, updated_at = now()
                 where id_siswa = ?
                """, s.nis(), s.nisn(), s.nama(), s.jenisKelamin(), s.tempatLahir(),
                s.tanggalLahir(),
                s.alamat(), s.noTelepon(), s.status(), s.id());
    }

    public static int hapusSiswa(long idSiswa) throws Exception {
        return Db.perbarui("delete from public.tb_siswa where id_siswa = ?", idSiswa);
    }

    // ---------- Kelas --------------------------------------------------

    private static final String TINGKAT_KE_ENUM =
            " (case ? when 7 then 'VII' when 8 then 'VIII' else 'IX' end)::public.tingkat_kelas ";

    /** Wali kelas tidak ada di tb_kelas; diambil dari tb_kelas_ajaran tahun aktif. */
    public static List<Kelas> daftarKelas() throws Exception {
        return Db.query("""
                select k.id_kelas, k.kode_kelas, k.nama_kelas,
                       case k.tingkat when 'VII' then 7 when 'VIII' then 8 else 9 end as tingkat,
                       coalesce((select ka.id_wali_kelas
                                   from public.tb_kelas_ajaran ka
                                   join public.tb_tahun_ajaran t on t.id_tahun_ajaran = ka.id_tahun_ajaran
                                  where ka.id_kelas = k.id_kelas and t.status_aktif
                                  limit 1), 0) as id_wali
                  from public.tb_kelas k order by k.tingkat, k.kode_kelas
                """, rs -> new Kelas(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getInt(4), rs.getLong(5)));
    }

    public static long simpanKelas(String kode, String nama, int tingkat, long idWali) throws Exception {
        long id = Db.sisipKembalikanId("""
                insert into public.tb_kelas (kode_kelas, nama_kelas, tingkat)
                values (?, ?, """ + TINGKAT_KE_ENUM + """
                ) returning id_kelas
                """, kode, nama, tingkat);
        setWaliKelas(id, idWali);
        return id;
    }

    public static int ubahKelas(long id, String kode, String nama, int tingkat, long idWali) throws Exception {
        int n = Db.perbarui("""
                update public.tb_kelas
                   set kode_kelas = ?, nama_kelas = ?, tingkat = """ + TINGKAT_KE_ENUM + """
                       , updated_at = now()
                 where id_kelas = ?
                """, kode, nama, tingkat, id);
        setWaliKelas(id, idWali);
        return n;
    }

    /** Simpan wali kelas pada tb_kelas_ajaran untuk tahun ajaran yang aktif. */
    private static void setWaliKelas(long idKelas, long idWali) throws Exception {
        TahunAjaran ta = tahunAjaranAktif();
        if (ta == null) return;
        Db.perbarui("""
                insert into public.tb_kelas_ajaran (id_kelas, id_tahun_ajaran, id_wali_kelas)
                values (?, ?, ?)
                on conflict (id_kelas, id_tahun_ajaran)
                do update set id_wali_kelas = excluded.id_wali_kelas
                """, idKelas, ta.id(), idWali > 0 ? idWali : null);
    }

    public static int hapusKelas(long id) throws Exception {
        return Db.perbarui("delete from public.tb_kelas where id_kelas = ?", id);
    }

    // ---------- Tahun ajaran -------------------------------------------

    public static List<TahunAjaran> daftarTahunAjaran() throws Exception {
        return Db.query("""
                select t.id_tahun_ajaran, t.tahun_mulai, t.tahun_selesai,
                       t.semester::text, t.status_aktif
                  from public.tb_tahun_ajaran t
                 order by t.tahun_mulai desc, t.semester desc
                """, rs -> new TahunAjaran(rs.getLong(1), rs.getInt(2), rs.getInt(3),
                        rs.getString(4), rs.getBoolean(5)));
    }

    public static TahunAjaran tahunAjaranAktif() throws Exception {
        return Db.satu("""
                select id_tahun_ajaran, tahun_mulai, tahun_selesai, semester::text, status_aktif
                  from public.tb_tahun_ajaran where status_aktif limit 1
                """, rs -> new TahunAjaran(rs.getLong(1), rs.getInt(2), rs.getInt(3),
                        rs.getString(4), rs.getBoolean(5)));
    }

    public static long simpanTahunAjaran(int mulai, int selesai, String semester) throws Exception {
        Db.perbarui("update public.tb_tahun_ajaran set status_aktif = false");
        return Db.sisipKembalikanId("""
                insert into public.tb_tahun_ajaran (tahun_mulai, tahun_selesai, semester, status_aktif)
                values (?, ?, ?::public.semester_ajaran, true) returning id_tahun_ajaran
                """, mulai, selesai, semester);
    }

    /** Aktifkan satu tahun ajaran; nonaktifkan yang lain. */
    public static void aktifkanTahunAjaran(long id) throws Exception {
        Db.perbarui("update public.tb_tahun_ajaran set status_aktif = false where status_aktif");
        Db.perbarui("update public.tb_tahun_ajaran set status_aktif = true where id_tahun_ajaran = ?", id);
    }

    // ---------- Kelas–tahun ajaran & penempatan ------------------------

    public static List<KelasAjaran> daftarKelasAjaran(long idTahunAjaran) throws Exception {
        return Db.query("""
                select ka.id_kelas_ajaran, ka.id_kelas, ka.id_tahun_ajaran,
                       coalesce(ka.id_wali_kelas, 0) as id_wali,
                       k.nama_kelas,
                       t.tahun_mulai || '/' || t.tahun_selesai || ' ' || t.semester::text as label
                  from public.tb_kelas_ajaran ka
                  join public.tb_kelas k        on k.id_kelas = ka.id_kelas
                  join public.tb_tahun_ajaran t on t.id_tahun_ajaran = ka.id_tahun_ajaran
                 where ka.id_tahun_ajaran = ?
                 order by k.tingkat, k.kode_kelas
                """, rs -> new KelasAjaran(rs.getLong(1), rs.getLong(2), rs.getLong(3),
                        rs.getLong(4), rs.getString(5), rs.getString(6)), idTahunAjaran);
    }

    public static long simpanKelasAjaran(long idKelas, long idTahunAjaran, long idWali) throws Exception {
        return Db.sisipKembalikanId("""
                insert into public.tb_kelas_ajaran (id_kelas, id_tahun_ajaran, id_wali_kelas)
                values (?, ?, ?)
                on conflict (id_kelas, id_tahun_ajaran)
                do update set id_wali_kelas = excluded.id_wali_kelas
                returning id_kelas_ajaran
                """, idKelas, idTahunAjaran, idWali > 0 ? idWali : null);
    }

    public static List<Siswa> siswaDiKelasAjaran(long idKelasAjaran) throws Exception {
        return Db.query("select " + KOLOM_SISWA + """
                  from public.tb_siswa_kelas sk
                  join public.tb_siswa s on s.id_siswa = sk.id_siswa
                 where sk.id_kelas_ajaran = ? and sk.status = 'AKTIF'
                 order by s.nama_siswa
                """, Repositori::petakanSiswa, idKelasAjaran);
    }

    public static void tempatkanSiswa(long idSiswa, long idKelasAjaran) throws Exception {
        // Index unik parsial: hanya boleh satu penempatan AKTIF per siswa.
        Db.perbarui("""
                update public.tb_siswa_kelas set status = 'PINDAH'
                 where id_siswa = ? and status = 'AKTIF' and id_kelas_ajaran <> ?
                """, idSiswa, idKelasAjaran);
        Db.perbarui("""
                insert into public.tb_siswa_kelas (id_siswa, id_kelas_ajaran, status)
                values (?, ?, 'AKTIF')
                on conflict (id_siswa, id_kelas_ajaran)
                do update set status = 'AKTIF'
                """, idSiswa, idKelasAjaran);
    }

    public static int keluarkanDariKelas(long idSiswa, long idKelasAjaran) throws Exception {
        return Db.perbarui("""
                update public.tb_siswa_kelas set status = 'PINDAH'
                 where id_siswa = ? and id_kelas_ajaran = ? and status = 'AKTIF'
                """, idSiswa, idKelasAjaran);
    }

    // ---------- Guru ---------------------------------------------------

    public static List<Guru> daftarGuru() throws Exception {
        return Db.query("""
                select g.id_guru, coalesce(g.nip,'') as nip, g.nama_guru as nama,
                       coalesce(g.jenis_kelamin::text,'L'), coalesce(g.no_telepon,'') as telepon,
                       coalesce(g.alamat,'') as alamat
                  from public.tb_guru g order by g.nama_guru
                """, rs -> new Guru(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getString(5), rs.getString(6)));
    }

    public static long simpanGuru(String nip, String nama, String jk, String telepon) throws Exception {
        return Db.sisipKembalikanId("""
                insert into public.tb_guru (nip, nama_guru, jenis_kelamin, no_telepon)
                values (nullif(?, ''), ?, ?::public.jenis_kelamin, nullif(?, ''))
                returning id_guru
                """, nip, nama, jk, telepon);
    }

    /** Insert dari objek Guru (form hanya mengisi nip/nama/telepon). */
    public static long simpanGuru(Guru g) throws Exception {
        return simpanGuru(g.nip(), g.nama(), g.jenisKelamin(), g.telepon());
    }

    /** Ubah data guru; jenis_kelamin tidak diubah karena form tidak memintanya. */
    public static int ubahGuru(Guru g) throws Exception {
        return Db.perbarui("""
                update public.tb_guru
                   set nip = nullif(?, ''), nama_guru = ?, no_telepon = nullif(?, ''),
                       alamat = nullif(?, ''), updated_at = now()
                 where id_guru = ?
                """, g.nip(), g.nama(), g.telepon(), g.alamat(), g.id());
    }

    public static int hapusGuru(long id) throws Exception {
        return Db.perbarui("delete from public.tb_guru where id_guru = ?", id);
    }
}
