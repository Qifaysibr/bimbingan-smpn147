package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.HasilSosiometri;
import com.smpn147.bimbingan.model.Models.KegiatanSosiometri;
import com.smpn147.bimbingan.model.Models.PertanyaanSosiometri;
import com.smpn147.bimbingan.model.Models.PesertaSosiometri;
import com.smpn147.bimbingan.model.Models.VoteSosiometri;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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

    // ---------------------------------------------------------------------
    // VOTE SISWA
    // Vote disimpan pada tb_sosiometri_jawaban (pemilih) dan
    // tb_sosiometri_pilihan (teman yang dipilih) sehingga hubungan antar siswa
    // langsung tampil sebagai garis pada diagram sosiometri.
    // ---------------------------------------------------------------------

    /** Pertanyaan pertama pada kegiatan; {@code null} bila belum ada pertanyaan. */
    public static PertanyaanSosiometri pertanyaan(long idKegiatan) {
        List<Map<String, Object>> hasil = Db.maps("""
                select id_pertanyaan, kriteria, pertanyaan, maksimal_pilihan
                  from public.tb_sosiometri_pertanyaan
                 where id_sosiometri = ?
                 order by id_pertanyaan
                 limit 1
                """, idKegiatan);
        if (hasil.isEmpty()) {
            return null;
        }
        Map<String, Object> r = hasil.get(0);
        return new PertanyaanSosiometri(
                ReferensiDao.angka(r.get("id_pertanyaan")),
                (String) r.get("kriteria"),
                (String) r.get("pertanyaan"),
                (int) ReferensiDao.angka(r.get("maksimal_pilihan")));
    }

    /** Siswa aktif anggota kelas kegiatan: calon pemilih sekaligus calon dipilih. */
    public static List<PesertaSosiometri> peserta(long idKegiatan) {
        List<PesertaSosiometri> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select s.id_siswa, s.nis, s.nama_siswa
                  from public.tb_sosiometri so
                  join public.tb_siswa_kelas sk
                    on sk.id_kelas_ajaran = so.id_kelas_ajaran and sk.status = 'AKTIF'
                  join public.tb_siswa s on s.id_siswa = sk.id_siswa
                 where so.id_sosiometri = ? and s.status_siswa = 'AKTIF'
                 order by s.nama_siswa
                """, idKegiatan)) {
            list.add(new PesertaSosiometri(
                    ReferensiDao.angka(r.get("id_siswa")),
                    (String) r.get("nis"),
                    (String) r.get("nama_siswa")));
        }
        return list;
    }

    /** Id siswa yang sudah dipilih oleh seorang pemilih (untuk mengisi ceklis). */
    public static List<Long> pilihanPemilih(long idKegiatan, long idPemilih) {
        List<Long> list = new ArrayList<>();
        for (Object[] r : Db.rows("""
                select sp.id_siswa_dipilih
                  from public.tb_sosiometri_pilihan sp
                  join public.tb_sosiometri_jawaban j on j.id_jawaban = sp.id_jawaban
                  join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
                 where p.id_sosiometri = ? and j.id_siswa = ?
                """, idKegiatan, idPemilih)) {
            list.add(((Number) r[0]).longValue());
        }
        return list;
    }

    /** Semua vote yang sudah tercatat pada satu kegiatan, terbaru lebih dulu. */
    public static List<VoteSosiometri> vote(long idKegiatan) {
        List<VoteSosiometri> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select sp.id_pilihan, j.id_siswa as id_pemilih,
                       pem.nama_siswa as pemilih, tuj.nama_siswa as dipilih,
                       coalesce(sp.alasan_pilihan, '') as alasan,
                       to_char(j.tanggal_jawab, 'DD/MM/YYYY HH24:MI') as waktu
                  from public.tb_sosiometri_pilihan sp
                  join public.tb_sosiometri_jawaban j on j.id_jawaban = sp.id_jawaban
                  join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
                  join public.tb_siswa pem on pem.id_siswa = j.id_siswa
                  join public.tb_siswa tuj on tuj.id_siswa = sp.id_siswa_dipilih
                 where p.id_sosiometri = ?
                 order by j.tanggal_jawab desc, pem.nama_siswa, tuj.nama_siswa
                """, idKegiatan)) {
            list.add(new VoteSosiometri(
                    ReferensiDao.angka(r.get("id_pilihan")),
                    ReferensiDao.angka(r.get("id_pemilih")),
                    (String) r.get("pemilih"),
                    (String) r.get("dipilih"),
                    (String) r.get("alasan"),
                    (String) r.get("waktu")));
        }
        return list;
    }

    /** Jumlah siswa yang sudah memberi vote pada satu kegiatan. */
    public static long jumlahPemilih(long idKegiatan) {
        return Db.count("""
                select count(distinct j.id_siswa)
                  from public.tb_sosiometri_jawaban j
                  join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
                 where p.id_sosiometri = ?
                """, idKegiatan);
    }

    /**
     * Simpan vote seorang siswa. Bila siswa itu sudah pernah memilih, pilihan
     * lamanya diganti dengan pilihan baru (satu jawaban per pertanyaan).
     */
    public static void simpanVote(long idPertanyaan, long idPemilih, List<Long> idDipilih,
                                  String alasan) {
        if (idDipilih == null || idDipilih.isEmpty()) {
            throw new Db.DbException("Pilih minimal satu teman sebelum menyimpan vote.");
        }
        Db.withTransaction(con -> {
            long idJawaban = cariJawaban(con, idPertanyaan, idPemilih);
            if (idJawaban == 0) {
                idJawaban = buatJawaban(con, idPertanyaan, idPemilih);
            } else {
                segarkanJawaban(con, idJawaban);
                hapusPilihanJawaban(con, idJawaban);
            }
            simpanPilihan(con, idJawaban, idDipilih, alasan);
        });
    }

    /** Hapus satu baris vote (satu pilihan teman). */
    public static void hapusVote(long idPilihan) {
        Db.exec("delete from public.tb_sosiometri_pilihan where id_pilihan = ?", idPilihan);
    }

    /** Hapus seluruh vote seorang siswa pada satu kegiatan. */
    public static void hapusVoteSiswa(long idKegiatan, long idPemilih) {
        Db.exec("""
                delete from public.tb_sosiometri_jawaban
                 where id_siswa = ?
                   and id_pertanyaan in (select id_pertanyaan
                                           from public.tb_sosiometri_pertanyaan
                                          where id_sosiometri = ?)
                """, idPemilih, idKegiatan);
    }

    private static long cariJawaban(java.sql.Connection con, long idPertanyaan, long idPemilih)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                select id_jawaban from public.tb_sosiometri_jawaban
                 where id_pertanyaan = ? and id_siswa = ?
                """)) {
            ps.setLong(1, idPertanyaan);
            ps.setLong(2, idPemilih);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private static long buatJawaban(java.sql.Connection con, long idPertanyaan, long idPemilih)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                insert into public.tb_sosiometri_jawaban (id_pertanyaan, id_siswa)
                values (?, ?)
                returning id_jawaban
                """)) {
            ps.setLong(1, idPertanyaan);
            ps.setLong(2, idPemilih);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static void segarkanJawaban(java.sql.Connection con, long idJawaban)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                update public.tb_sosiometri_jawaban set tanggal_jawab = now()
                 where id_jawaban = ?
                """)) {
            ps.setLong(1, idJawaban);
            ps.executeUpdate();
        }
    }

    private static void hapusPilihanJawaban(java.sql.Connection con, long idJawaban)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "delete from public.tb_sosiometri_pilihan where id_jawaban = ?")) {
            ps.setLong(1, idJawaban);
            ps.executeUpdate();
        }
    }

    private static void simpanPilihan(java.sql.Connection con, long idJawaban,
                                      List<Long> idDipilih, String alasan) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                insert into public.tb_sosiometri_pilihan
                    (id_jawaban, id_siswa_dipilih, alasan_pilihan)
                values (?, ?, ?)
                """)) {
            String catatan = alasan == null || alasan.isBlank() ? null : alasan.trim();
            for (Long id : idDipilih) {
                ps.setLong(1, idJawaban);
                ps.setLong(2, id);
                ps.setString(3, catatan);
                ps.addBatch();
            }
            ps.executeBatch();
        }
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
