package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import java.util.List;
import java.util.Map;

/** Angka ringkas untuk halaman Dashboard. */
public final class DashboardDao {

    private DashboardDao() {
    }

    public record Statistik(long siswa, long kelas, long guru, long catatanBulanIni,
                            long bimbinganBulanIni, long kegiatanSosiometri) {
    }

    public static Statistik statistik() {
        Map<String, Object> r = Db.maps("""
                select (select count(*) from public.tb_siswa where status_siswa = 'AKTIF') as siswa,
                       (select count(*) from public.tb_kelas) as kelas,
                       (select count(*) from public.tb_guru where status_guru = 'AKTIF') as guru,
                       (select count(*) from public.tb_catatan_perilaku
                         where date_trunc('month', tanggal_kejadian) = date_trunc('month', current_date)) as catatan,
                       (select count(*) from public.tb_bimbingan
                         where date_trunc('month', tanggal_bimbingan) = date_trunc('month', current_date)) as bimbingan,
                       (select count(*) from public.tb_sosiometri) as sosiometri
                """).get(0);
        return new Statistik(
                ReferensiDao.angka(r.get("siswa")),
                ReferensiDao.angka(r.get("kelas")),
                ReferensiDao.angka(r.get("guru")),
                ReferensiDao.angka(r.get("catatan")),
                ReferensiDao.angka(r.get("bimbingan")),
                ReferensiDao.angka(r.get("sosiometri")));
    }

    /** Lima catatan perilaku terbaru: tanggal, siswa, status, deskripsi. */
    public static List<Object[]> catatanTerbaru(int batas) {
        return Db.rows("""
                select c.tanggal_kejadian, s.nama_siswa, sp.nama_status, c.deskripsi
                  from public.tb_catatan_perilaku c
                  join public.tb_siswa s on s.id_siswa = c.id_siswa
                  join public.tb_status_perilaku sp on sp.id_status = c.id_status
                 order by c.tanggal_kejadian desc, c.id_catatan desc
                 limit ?
                """, batas);
    }

    /** Jumlah siswa per kelas pada tahun ajaran aktif. */
    public static List<Object[]> siswaPerKelas() {
        return Db.rows("""
                select k.kode_kelas, count(sk.id_siswa)
                  from public.tb_kelas k
                  left join public.tb_kelas_ajaran ka on ka.id_kelas = k.id_kelas
                  left join public.tb_siswa_kelas sk on sk.id_kelas_ajaran = ka.id_kelas_ajaran
                       and sk.status = 'AKTIF'
                 group by k.kode_kelas
                 order by k.kode_kelas
                """);
    }

    /** Jumlah catatan perilaku per status. */
    public static List<Object[]> catatanPerStatus() {
        return Db.rows("""
                select sp.nama_status, count(c.id_catatan)
                  from public.tb_status_perilaku sp
                  left join public.tb_catatan_perilaku c on c.id_status = sp.id_status
                 group by sp.nama_status, sp.kode_status
                 order by sp.kode_status
                """);
    }

    /** Siswa dengan catatan pemantauan terbanyak (perlu perhatian). */
    public static List<Object[]> siswaPerluPerhatian(int batas) {
        return Db.rows("""
                select s.nama_siswa, count(c.id_catatan) as jumlah
                  from public.tb_catatan_perilaku c
                  join public.tb_siswa s on s.id_siswa = c.id_siswa
                  join public.tb_status_perilaku sp on sp.id_status = c.id_status
                 where sp.kategori = 'PEMANTAUAN'
                 group by s.nama_siswa
                 order by jumlah desc, s.nama_siswa
                 limit ?
                """, batas);
    }
}
