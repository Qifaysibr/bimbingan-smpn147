-- ---------------------------------------------------------------------------
-- 03_bimbingan_fleksibel.sql
-- Migrasi untuk versi mobile Android: guru BK dan jenis bimbingan boleh
-- kosong saat mencatat bimbingan dari Android (id_guru/id_jenis_bimbingan
-- tidak dikirim oleh form bimbingan mobile).
--
-- Jalankan sekali, memakai koneksi langsung (bukan pooler):
--   psql "$DATABASE_URL_UNPOOLED" -f sql/03_bimbingan_fleksibel.sql
-- ---------------------------------------------------------------------------

alter table public.tb_bimbingan
    alter column id_guru drop not null;

alter table public.tb_bimbingan
    alter column id_jenis_bimbingan drop not null;
