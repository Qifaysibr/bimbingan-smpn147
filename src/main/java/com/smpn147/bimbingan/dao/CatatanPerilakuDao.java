package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.CatatanPerilaku;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** CRUD catatan perilaku siswa. */
public final class CatatanPerilakuDao {

    private static final String SELECT = """
            select c.id_catatan, c.tanggal_kejadian, s.nis, s.nama_siswa,
                   coalesce(k.kode_kelas, '-') as kelas,
                   sp.nama_status, sp.kategori::text as kategori,
                   c.jenis_perilaku, c.deskripsi, coalesce(c.tindak_lanjut, '-') as tindak_lanjut,
                   g.nama_guru
              from public.tb_catatan_perilaku c
              join public.tb_siswa s on s.id_siswa = c.id_siswa
              join public.tb_guru g on g.id_guru = c.id_guru
              join public.tb_status_perilaku sp on sp.id_status = c.id_status
              left join public.tb_siswa_kelas sk on sk.id_siswa = s.id_siswa and sk.status = 'AKTIF'
              left join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = sk.id_kelas_ajaran
              left join public.tb_kelas k on k.id_kelas = ka.id_kelas
            """;

    private CatatanPerilakuDao() {
    }

    /**
     * Cari catatan perilaku dengan filter opsional.
     *
     * @param kata      kata kunci nama/NIS siswa (boleh kosong)
     * @param kodeKelas kode kelas, mis. "VIII-A" (null = semua)
     * @param kategori  "POSITIF"/"PEMANTAUAN" (null = semua)
     * @param dari      tanggal awal (null = tanpa batas)
     * @param sampai    tanggal akhir (null = tanpa batas)
     */
    public static List<CatatanPerilaku> cari(String kata, String kodeKelas, String kategori,
                                             LocalDate dari, LocalDate sampai) {
        StringBuilder sql = new StringBuilder(SELECT).append(" where 1 = 1");
        List<Object> args = new ArrayList<>();

        if (kata != null && !kata.isBlank()) {
            sql.append(" and (s.nama_siswa ilike ? or s.nis ilike ?)");
            args.add("%" + kata.trim() + "%");
            args.add("%" + kata.trim() + "%");
        }
        if (kodeKelas != null && !kodeKelas.isBlank() && !"-".equals(kodeKelas)) {
            sql.append(" and k.kode_kelas = ?");
            args.add(kodeKelas);
        }
        if (kategori != null && !kategori.isBlank()) {
            sql.append(" and sp.kategori = ?::public.kategori_perilaku");
            args.add(kategori);
        }
        if (dari != null) {
            sql.append(" and c.tanggal_kejadian >= ?");
            args.add(Date.valueOf(dari));
        }
        if (sampai != null) {
            sql.append(" and c.tanggal_kejadian <= ?");
            args.add(Date.valueOf(sampai));
        }
        sql.append(" order by c.tanggal_kejadian desc, s.nama_siswa");

        List<CatatanPerilaku> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps(sql.toString(), args.toArray())) {
            list.add(petakan(r));
        }
        return list;
    }

    public static List<CatatanPerilaku> perSiswa(long idSiswa) {
        List<CatatanPerilaku> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps(SELECT + """
                 where c.id_siswa = ?
                 order by c.tanggal_kejadian desc
                """, idSiswa)) {
            list.add(petakan(r));
        }
        return list;
    }

    public static long simpan(long idSiswa, long idGuru, long idStatus, LocalDate tanggal,
                              String jenis, String deskripsi, String tindakLanjut) {
        return Db.insert("""
                insert into public.tb_catatan_perilaku
                    (id_siswa, id_guru, id_status, tanggal_kejadian, jenis_perilaku, deskripsi, tindak_lanjut)
                values (?, ?, ?, ?, ?, ?, ?)
                returning id_catatan
                """, idSiswa, idGuru, idStatus, Date.valueOf(tanggal), jenis.trim(),
                deskripsi.trim(), GuruDao.kosongJadiNull(tindakLanjut));
    }

    public static void ubah(long idCatatan, long idSiswa, long idGuru, long idStatus,
                            LocalDate tanggal, String jenis, String deskripsi, String tindakLanjut) {
        Db.exec("""
                update public.tb_catatan_perilaku
                   set id_siswa = ?, id_guru = ?, id_status = ?, tanggal_kejadian = ?,
                       jenis_perilaku = ?, deskripsi = ?, tindak_lanjut = ?
                 where id_catatan = ?
                """, idSiswa, idGuru, idStatus, Date.valueOf(tanggal), jenis.trim(),
                deskripsi.trim(), GuruDao.kosongJadiNull(tindakLanjut), idCatatan);
    }

    public static void hapus(long idCatatan) {
        Db.exec("delete from public.tb_catatan_perilaku where id_catatan = ?", idCatatan);
    }

    public static long jumlahBulanIni() {
        return Db.count("""
                select count(*) from public.tb_catatan_perilaku
                 where date_trunc('month', tanggal_kejadian) = date_trunc('month', current_date)
                """);
    }

    public static List<Object[]> rekapKategori() {
        return Db.rows("""
                select sp.kategori::text, count(*)
                  from public.tb_catatan_perilaku c
                  join public.tb_status_perilaku sp on sp.id_status = c.id_status
                 group by sp.kategori
                 order by 1
                """);
    }

    private static CatatanPerilaku petakan(Map<String, Object> r) {
        Object tgl = r.get("tanggal_kejadian");
        return new CatatanPerilaku(
                ReferensiDao.angka(r.get("id_catatan")),
                tgl == null ? "-" : tgl.toString(),
                (String) r.get("nis"),
                (String) r.get("nama_siswa"),
                (String) r.get("kelas"),
                (String) r.get("nama_status"),
                (String) r.get("kategori"),
                (String) r.get("jenis_perilaku"),
                (String) r.get("deskripsi"),
                (String) r.get("tindak_lanjut"),
                (String) r.get("nama_guru"));
    }
}
