package com.smpn147.bimbingan.mobile.db;

import com.smpn147.bimbingan.mobile.model.Models.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

/**
 * Akses data sosiometri: daftar kegiatan, hasil (indegree = pilihan diterima),
 * dan edges pemilih -> dipilih untuk menggambar diagram (sociogram Moreno).
 *
 * Rantai relasi di skema kanonik:
 *   tb_sosiometri -> tb_sosiometri_pertanyaan -> tb_sosiometri_jawaban
 *                                                     |
 *                                        tb_sosiometri_pilihan (id_siswa_dipilih)
 */
public final class RepositoriSosiometri {
    private RepositoriSosiometri() {}

    // ---------- Model ---------------------------------------------------

    /** Satu kegiatan sosiometri (baris tb_sosiometri). */
    public record Kegiatan(long id, String nama, String tanggal, String status,
                           long jumlahPertanyaan, long jumlahResponden) {}

    /** Node diagram: siswa + jumlah pilihan yang diterima (indegree). */
    public record NodeSosiometri(long idSiswa, String nama, long diterima) {}

    /** Edge diagram: pemilih -> dipilih dengan bobot jumlah pilihan. */
    public record EdgeSosiometri(long idPemilih, long idDipilih, long bobot) {}

    /** Paket hasil lengkap untuk satu kegiatan. */
    public record HasilSosiometri(String namaKegiatan, String tanggal, String status,
                                  List<NodeSosiometri> node, List<EdgeSosiometri> edge) {}

    /** Satu pertanyaan pada kegiatan sosiometri (baris tb_sosiometri_pertanyaan). */
    public record Pertanyaan(long id, String kriteria, String pertanyaan, int maksimal) {
        @Override public String toString() { return pertanyaan; }
    }

    /** Pertanyaan pertama sebuah kegiatan; {@code null} bila belum ada pertanyaan. */
    public static Pertanyaan pertanyaan(long idSosiometri) throws Exception {
        return Db.satu("""
                select id_pertanyaan, kriteria, pertanyaan, maksimal_pilihan
                  from public.tb_sosiometri_pertanyaan
                 where id_sosiometri = ?
                 order by id_pertanyaan
                 limit 1
                """, rs -> new Pertanyaan(
                        rs.getLong("id_pertanyaan"),
                        rs.getString("kriteria"),
                        rs.getString("pertanyaan"),
                        rs.getInt("maksimal_pilihan")),
                idSosiometri);
    }

    // ---------- Vote (input pilihan siswa) -------------------------------

    /** Siswa yang boleh memberi dan menerima pilihan pada satu kegiatan. */
    public record Peserta(long id, String nis, String nama) {
        @Override public String toString() { return nama; }
    }

    public static List<Peserta> peserta(long idSosiometri) throws Exception {
        return Db.query("""
                select s.id_siswa, s.nis, s.nama_siswa
                  from public.tb_siswa_kelas sk
                  join public.tb_siswa s on s.id_siswa = sk.id_siswa
                 where sk.id_kelas_ajaran =
                       (select id_kelas_ajaran from public.tb_sosiometri where id_sosiometri = ?)
                   and sk.status = 'AKTIF' and s.status_siswa = 'AKTIF'
                 order by s.nama_siswa
                """, rs -> new Peserta(
                        rs.getLong("id_siswa"),
                        rs.getString("nis"),
                        rs.getString("nama_siswa")),
                idSosiometri);
    }

    /** Id siswa yang sudah dipilih oleh seorang pemilih pada satu kegiatan. */
    public static List<Long> pilihanPemilih(long idSosiometri, long idPemilih) throws Exception {
        return Db.query("""
                select p.id_siswa_dipilih
                  from public.tb_sosiometri_pilihan p
                  join public.tb_sosiometri_jawaban j on j.id_jawaban = p.id_jawaban
                  join public.tb_sosiometri_pertanyaan q on q.id_pertanyaan = j.id_pertanyaan
                 where q.id_sosiometri = ? and j.id_siswa = ?
                 order by p.id_siswa_dipilih
                """, rs -> rs.getLong(1), idSosiometri, idPemilih);
    }

    /** Simpan vote satu pemilih; pilihan lama diganti dalam satu transaksi. */
    public static void simpanVote(long idPertanyaan, long idPemilih, List<Long> idDipilih,
                                  String alasan) throws Exception {
        if (idDipilih == null || idDipilih.isEmpty())
            throw new IllegalStateException("Pilih minimal satu teman sebelum menyimpan vote.");

        try (Connection c = Db.koneksi()) {
            c.setAutoCommit(false);
            try {
                long idJawaban = cariJawaban(c, idPertanyaan, idPemilih);
                if (idJawaban == 0) {
                    idJawaban = buatJawaban(c, idPertanyaan, idPemilih);
                } else {
                    perbarui(c, "update public.tb_sosiometri_jawaban set tanggal_jawab = now()"
                            + " where id_jawaban = ?", idJawaban);
                    perbarui(c, "delete from public.tb_sosiometri_pilihan where id_jawaban = ?",
                            idJawaban);
                }
                String catatan = alasan == null || alasan.isBlank() ? null : alasan.trim();
                try (PreparedStatement ps = c.prepareStatement("""
                        insert into public.tb_sosiometri_pilihan
                            (id_jawaban, id_siswa_dipilih, alasan_pilihan)
                        values (?, ?, ?)
                        """)) {
                    for (Long id : idDipilih) {
                        ps.setLong(1, idJawaban);
                        ps.setLong(2, id);
                        ps.setString(3, catatan);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Satu pilihan yang sudah tercatat: pemilih -> dipilih. */
    public record VoteTercatat(long idPilihan, long idPemilih, long idDipilih,
                               String pemilih, String dipilih) {}

    /** Semua vote tercatat pada satu kegiatan (terbaru dulu). */
    public static List<VoteTercatat> vote(long idSosiometri) throws Exception {
        return Db.query("""
                select p.id_pilihan, j.id_siswa as id_pemilih,
                       p.id_siswa_dipilih as id_dipilih,
                       pem.nama_siswa as pemilih, tuj.nama_siswa as dipilih
                  from public.tb_sosiometri_pilihan p
                  join public.tb_sosiometri_jawaban j on j.id_jawaban = p.id_jawaban
                  join public.tb_sosiometri_pertanyaan q on q.id_pertanyaan = j.id_pertanyaan
                  join public.tb_siswa pem on pem.id_siswa = j.id_siswa
                  join public.tb_siswa tuj on tuj.id_siswa = p.id_siswa_dipilih
                 where q.id_sosiometri = ?
                 order by j.tanggal_jawab desc, pem.nama_siswa, tuj.nama_siswa
                """, rs -> new VoteTercatat(
                        rs.getLong("id_pilihan"),
                        rs.getLong("id_pemilih"),
                        rs.getLong("id_dipilih"),
                        rs.getString("pemilih"),
                        rs.getString("dipilih")),
                idSosiometri);
    }

    /** Hapus satu baris vote (satu pilihan teman). */
    public static int hapusVote(long idPilihan) throws Exception {
        return Db.perbarui("delete from public.tb_sosiometri_pilihan where id_pilihan = ?",
                idPilihan);
    }

    /** Hapus seluruh vote seorang siswa pada satu kegiatan. */
    public static int hapusVoteSiswa(long idSosiometri, long idPemilih) throws Exception {
        return Db.perbarui("""
                delete from public.tb_sosiometri_jawaban
                 where id_siswa = ?
                   and id_pertanyaan in (select id_pertanyaan
                                           from public.tb_sosiometri_pertanyaan
                                          where id_sosiometri = ?)
                """, idPemilih, idSosiometri);
    }

    private static long cariJawaban(Connection c, long idPertanyaan, long idPemilih)
            throws Exception {
        try (PreparedStatement ps = c.prepareStatement("""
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

    private static long buatJawaban(Connection c, long idPertanyaan, long idPemilih)
            throws Exception {
        try (PreparedStatement ps = c.prepareStatement("""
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

    private static void perbarui(Connection c, String sql, long id) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    // ---------- Kegiatan -------------------------------------------------

    public static List<Kegiatan> daftarKegiatan() throws Exception {
        return Db.query("""
                select so.id_sosiometri,
                       so.nama_kegiatan,
                       to_char(so.tanggal_kegiatan, 'YYYY-MM-DD') as tanggal,
                       so.status_kegiatan::text,
                       (select count(*) from public.tb_sosiometri_pertanyaan p
                         where p.id_sosiometri = so.id_sosiometri) as jumlah_pertanyaan,
                       (select count(distinct j.id_siswa)
                          from public.tb_sosiometri_jawaban j
                          join public.tb_sosiometri_pertanyaan p2
                            on p2.id_pertanyaan = j.id_pertanyaan
                         where p2.id_sosiometri = so.id_sosiometri) as jumlah_responden
                  from public.tb_sosiometri so
                 order by so.tanggal_kegiatan desc, so.id_sosiometri desc
                """, rs -> new Kegiatan(
                        rs.getLong("id_sosiometri"),
                        rs.getString("nama_kegiatan"),
                        rs.getString("tanggal"),
                        rs.getString("status_kegiatan"),
                        rs.getLong("jumlah_pertanyaan"),
                        rs.getLong("jumlah_responden")));
    }

    // ---------- Hasil (nodes + edges) ------------------------------------

    public static HasilSosiometri hasil(long idSosiometri) throws Exception {
        String meta = Db.satu("""
                select nama_kegiatan || '|' ||
                       to_char(tanggal_kegiatan, 'YYYY-MM-DD') || '|' ||
                       status_kegiatan::text
                  from public.tb_sosiometri
                 where id_sosiometri = ?
                """, rs -> rs.getString(1), idSosiometri);
        if (meta == null) throw new IllegalStateException("Kegiatan tidak ditemukan");
        String[] bagian = meta.split("\\|", -1);

        List<NodeSosiometri> node = Db.query("""
                select s.id_siswa,
                       s.nama_siswa,
                       (select count(*)
                          from public.tb_sosiometri_pilihan p
                          join public.tb_sosiometri_jawaban j on j.id_jawaban = p.id_jawaban
                          join public.tb_sosiometri_pertanyaan q on q.id_pertanyaan = j.id_pertanyaan
                         where q.id_sosiometri = ?
                           and p.id_siswa_dipilih = s.id_siswa) as diterima
                  from public.tb_siswa_kelas sk
                  join public.tb_siswa s on s.id_siswa = sk.id_siswa
                 where sk.id_kelas_ajaran =
                       (select id_kelas_ajaran from public.tb_sosiometri where id_sosiometri = ?)
                   and sk.status = 'AKTIF' and s.status_siswa = 'AKTIF'
                 order by s.nama_siswa
                """, rs -> new NodeSosiometri(
                        rs.getLong("id_siswa"),
                        rs.getString("nama_siswa"),
                        rs.getLong("diterima")),
                idSosiometri, idSosiometri);

        List<EdgeSosiometri> edge = Db.query("""
                select j.id_siswa   as id_pemilih,
                       p.id_siswa_dipilih as id_dipilih,
                       count(*)     as bobot
                  from public.tb_sosiometri_pilihan p
                  join public.tb_sosiometri_jawaban j on j.id_jawaban = p.id_jawaban
                  join public.tb_sosiometri_pertanyaan q on q.id_pertanyaan = j.id_pertanyaan
                 where q.id_sosiometri = ?
                   and j.id_siswa <> p.id_siswa_dipilih
                 group by j.id_siswa, p.id_siswa_dipilih
                 order by bobot desc
                """, rs -> new EdgeSosiometri(
                        rs.getLong("id_pemilih"),
                        rs.getLong("id_dipilih"),
                        rs.getLong("bobot")),
                idSosiometri);

        return new HasilSosiometri(bagian[0], bagian[1], bagian[2], node, edge);
    }
}
