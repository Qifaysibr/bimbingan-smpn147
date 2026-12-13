-- ============================================================================
-- MIGRASI: VOTE SOSIOMETRI (pencatatan pilihan siswa)
-- Jalankan dengan koneksi DIRECT (bukan pooler):
--   psql "$DATABASE_URL_UNPOOLED" -f sql/04_sosiometri_vote.sql
--
-- Isi migrasi hanya menambah index & view bantu. Tabel vote sudah ada pada
-- skema kanonik (sql/01_schema.sql):
--   tb_sosiometri_jawaban  -> satu baris per siswa pemilih
--   tb_sosiometri_pilihan  -> satu baris per teman yang dipilih
-- Trigger validate_sosiometri_pilihan() sudah menolak memilih diri sendiri,
-- siswa di luar kelas, dan jumlah pilihan melebihi maksimal_pilihan.
-- Migrasi ini aman dijalankan berulang (idempotent).
-- ============================================================================

begin;

-- Mempercepat rekap vote per kegiatan dan pencarian pilihan seorang pemilih.
create index if not exists idx_pilihan_jawaban
    on public.tb_sosiometri_pilihan (id_jawaban);

create index if not exists idx_jawaban_kegiatan_siswa
    on public.tb_sosiometri_jawaban (id_pertanyaan, id_siswa);

-- Daftar vote lengkap (pemilih -> dipilih) siap dipakai halaman Vote & diagram.
create or replace view public.vw_vote_sosiometri as
select
    so.id_sosiometri,
    so.nama_kegiatan,
    so.id_kelas_ajaran,
    p.id_pertanyaan,
    pem.id_siswa      as id_pemilih,
    pem.nis           as nis_pemilih,
    pem.nama_siswa    as pemilih,
    tuj.id_siswa      as id_dipilih,
    tuj.nis           as nis_dipilih,
    tuj.nama_siswa    as dipilih,
    sp.alasan_pilihan,
    j.tanggal_jawab
from public.tb_sosiometri_pilihan sp
join public.tb_sosiometri_jawaban j on j.id_jawaban = sp.id_jawaban
join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
join public.tb_sosiometri so on so.id_sosiometri = p.id_sosiometri
join public.tb_siswa pem on pem.id_siswa = j.id_siswa
join public.tb_siswa tuj on tuj.id_siswa = sp.id_siswa_dipilih;

commit;
