package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.HasilSosiometri;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Kegiatan sosiometri, pertanyaan, serta rekap hasil pilihan siswa. */
public final class SosiometriDao {

    private SosiometriDao() {
    }

    public static List<KegiatanSosiometri> semua() {
        List<KegiatanSosiometri> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select so.id_sosiometri, so.nama_kegiatan, so.tanggal_kegiatan,
                       so.status_kegiatan::text as status,
                       coalesce(k.kode_kelas, '-') as kelas,
                       g.nama_guru,
                       coalesce(p.pertanyaan, '-') as pertanyaan,
                       coalesce(p.kriteria, '-') as kriteria,
                       coalesce(p.maksimal_pilihan, 0) as maksimal,
                       (select count(*) from public.tb_sosiometri_jawaban j
                          join public.tb_sosiometri_pertanyaan p2 on p2.id_pertanyaan = j.id_pertanyaan
                         where p2.id_sosiometri = so.id_sosiometri) as responden
                  from public.tb_sosiometri so
                  left join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = so.id_kelas_ajaran
                  left join public.tb_kelas k on k.id_kelas = ka.id_kelas
                  left join public.tb_guru g on g.id_guru = so.id_guru
                  left join lateral (
                        select pertanyaan, kriteria, maksimal_pilihan
                          from public.tb_sosiometri_pertanyaan
                         where id_sosiometri = so.id_sosiometri
                         order by id_pertanyaan limit 1
                  ) p on true
                 order by so.tanggal_kegiatan desc, so.id_sosiometri desc
                """)) {
            list.add(new KegiatanSosiometri(
                    ReferensiDao.angka(r.get("id_sosiometri")),
                    (String) r.get("nama_kegiatan"),
                    (String) r.get("kelas"),
                    (String) r.get("nama_guru"),
                    r.get("tanggal_kegiatan") == null ? "-" : r.get("tanggal_kegiatan").toString(),
                    (String) r.get("status"),
                    (String) r.get("pertanyaan"),
                    (int) ReferensiDao.angka(r.get("maksimal")),
                    (String) r.get("kriteria")));
        }
        return list;
    }

    /** Simpan kegiatan sosiometri beserta satu pertanyaan awalnya. */
    public static long simpan(String nama, long idKelasAjaran, long idGuru, LocalDate tanggal,
                              String status, String kriteria, String pertanyaan, int maksimal) {
        return Db.withTransactionGet(con -> {
            long idKegiatan;
            try (PreparedStatement ps = con.prepareStatement("""
                    insert into public.tb_sosiometri
                        (nama_kegiatan, id_kelas_ajaran, id_guru, tanggal_kegiatan, status_kegiatan)
                    values (?, ?, ?, ?, ?::public.status_kegiatan_sosiometri)
                    returning id_sosiometri
                    """)) {
                ps.setString(1, nama.trim());
                ps.setLong(2, idKelasAjaran);
                ps.setLong(3, idGuru);
                ps.setDate(4, Date.valueOf(tanggal));
                ps.setString(5, status);
                try (var rs = ps.executeQuery()) {
                    rs.next();
                    idKegiatan = rs.getLong(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement("""
                    insert into public.tb_sosiometri_pertanyaan
                        (id_sosiometri, kriteria, pertanyaan, maksimal_pilihan)
                    values (?, ?, ?, ?)
                    """)) {
                ps.setLong(1, idKegiatan);
                ps.setString(2, kriteria.trim());
                ps.setString(3, pertanyaan.trim());
                ps.setInt(4, maksimal);
                ps.executeUpdate();
            }
            return idKegiatan;
        });
    }

    public static void ubahStatus(long idKegiatan, String status) {
        Db.exec("""
                update public.tb_sosiometri
                   set status_kegiatan = ?::public.status_kegiatan_sosiometri
                 where id_sosiometri = ?
                """, status, idKegiatan);
    }

    public static void hapus(long idKegiatan) {
        Db.exec("delete from public.tb_sosiometri where id_sosiometri = ?", idKegiatan);
    }

    /** Rekap jumlah dipilih per siswa pada satu kegiatan. */
    public static List<HasilSosiometri> hasil(long idKegiatan) {
        List<HasilSosiometri> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select v.nis, v.nama_siswa, v.kriteria, v.jumlah_dipilih,
                       coalesce(k.kode_kelas, '-') as kelas
                  from public.vw_hasil_sosiometri v
                  left join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = v.id_kelas_ajaran
                  left join public.tb_kelas k on k.id_kelas = ka.id_kelas
                 where v.id_sosiometri = ?
                 order by v.jumlah_dipilih desc, v.nama_siswa
                """, idKegiatan)) {
            list.add(new HasilSosiometri(
                    (String) r.get("nis"),
                    (String) r.get("nama_siswa"),
                    (String) r.get("kelas"),
                    (String) r.get("kriteria"),
                    ReferensiDao.angka(r.get("jumlah_dipilih"))));
        }
        return list;
    }

    /** Daftar pilihan (dari -> ke) beserta jumlahnya, untuk diagram sosiometri. */
    public static List<Object[]> pilihan(long idKegiatan) {
        return Db.rows("""
                select asal.nama_siswa as dari, tujuan.nama_siswa as ke, count(*) as jumlah
                  from public.tb_sosiometri_jawaban j
                  join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
                  join public.tb_sosiometri_pilihan sp on sp.id_jawaban = j.id_jawaban
                  join public.tb_siswa asal on asal.id_siswa = j.id_siswa
                  join public.tb_siswa tujuan on tujuan.id_siswa = sp.id_siswa_dipilih
                 where p.id_sosiometri = ?
                 group by asal.nama_siswa, tujuan.nama_siswa
                 order by 3 desc
                """, idKegiatan);
    }

    public static List<String> pesertaKegiatan(long idKegiatan) {
        List<String> list = new ArrayList<>();
        for (Object[] r : Db.rows("""
                select distinct s.nama_siswa
                  from public.tb_sosiometri so
                  join public.tb_siswa_kelas sk on sk.id_kelas_ajaran = so.id_kelas_ajaran and sk.status = 'AKTIF'
                  join public.tb_siswa s on s.id_siswa = sk.id_siswa
                 where so.id_sosiometri = ?
                 order by 1
                """, idKegiatan)) {
            list.add((String) r[0]);
        }
        return list;
    }

    public static long jumlahKegiatan() {
        return Db.count("select count(*) from public.tb_sosiometri");
    }

    /** Riwayat seorang siswa dipilih teman pada setiap kegiatan sosiometri. */
    public static List<Object[]> riwayatSiswa(long idSiswa) {
        return Db.rows("""
                select so.nama_kegiatan, so.tanggal_kegiatan, p.kriteria, count(sp.id_pilihan) as jumlah
                  from public.tb_sosiometri_pilihan sp
                  join public.tb_sosiometri_jawaban j on j.id_jawaban = sp.id_jawaban
                  join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
                  join public.tb_sosiometri so on so.id_sosiometri = p.id_sosiometri
                 where sp.id_siswa_dipilih = ?
                 group by so.nama_kegiatan, so.tanggal_kegiatan, p.kriteria
                 order by so.tanggal_kegiatan desc
                """, idSiswa);
    }
}
