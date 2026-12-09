-- ============================================================================
-- ROW LEVEL SECURITY - Aplikasi Bimbingan Siswa SMPN 147
-- Jalankan setelah 01_schema.sql dan 02_seed_demo.sql.
--
-- Catatan penting:
-- - Aplikasi desktop masuk memakai koneksi PostgreSQL biasa (user postgres dari
--   dashboard Supabase), sehingga bypass RLS. Policy di bawah melindungi akses
--   lewat Supabase REST/SDK (anon & authenticated).
-- - Prinsip: anon tidak mendapat akses apa pun; authenticated dibatasi menurut
--   role pada public.tb_user.
-- - Catatan bimbingan/konseling hanya untuk ADMIN dan GURU_BK.
-- ============================================================================
begin;

-- --------------------------------------------------------------- helper role
create or replace function public.peran_saya()
returns text
language sql
stable
security definer
set search_path = public
as $$
    select u.role::text from public.tb_user u where u.id_user = auth.uid();
$$;

create or replace function public.guru_saya()
returns bigint
language sql
stable
security definer
set search_path = public
as $$
    select u.id_guru from public.tb_user u where u.id_user = auth.uid();
$$;

-- Guru BK / Admin boleh melihat seluruh data akademik.
create or replace function public.boleh_akademik()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select coalesce(public.peran_saya() in ('ADMIN', 'GURU_BK'), false);
$$;

-- Wali kelas hanya boleh melihat siswa pada kelas yang dibimbingnya.
create or replace function public.siswa_di_kelas_saya(p_id_siswa bigint)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
          from public.tb_siswa_kelas sk
          join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = sk.id_kelas_ajaran
         where sk.id_siswa = p_id_siswa
           and sk.status = 'AKTIF'
           and ka.id_wali_kelas = public.guru_saya()
    );
$$;

-- ------------------------------------------------------------ aktifkan policy
-- (RLS sudah diaktifkan pada 01_schema.sql; di sini hanya policy-nya.)

-- tb_user: pengguna hanya melihat datanya sendiri, admin melihat semuanya.
drop policy if exists user_baca_sendiri on public.tb_user;
create policy user_baca_sendiri on public.tb_user
    for select to authenticated
    using (id_user = auth.uid() or public.peran_saya() = 'ADMIN');

drop policy if exists user_kelola_admin on public.tb_user;
create policy user_kelola_admin on public.tb_user
    for all to authenticated
    using (public.peran_saya() = 'ADMIN')
    with check (public.peran_saya() = 'ADMIN');

-- ---------------------------------------------------------------- data master
drop policy if exists guru_baca on public.tb_guru;
create policy guru_baca on public.tb_guru
    for select to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK', 'WALI_KELAS'));

drop policy if exists guru_kelola_admin on public.tb_guru;
create policy guru_kelola_admin on public.tb_guru
    for all to authenticated
    using (public.peran_saya() = 'ADMIN')
    with check (public.peran_saya() = 'ADMIN');

drop policy if exists siswa_baca on public.tb_siswa;
create policy siswa_baca on public.tb_siswa
    for select to authenticated
    using (public.boleh_akademik() or public.siswa_di_kelas_saya(id_siswa));

drop policy if exists siswa_kelola on public.tb_siswa;
create policy siswa_kelola on public.tb_siswa
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

drop policy if exists kelas_baca on public.tb_kelas;
create policy kelas_baca on public.tb_kelas
    for select to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK', 'WALI_KELAS'));

drop policy if exists kelas_kelola on public.tb_kelas;
create policy kelas_kelola on public.tb_kelas
    for all to authenticated
    using (public.peran_saya() = 'ADMIN')
    with check (public.peran_saya() = 'ADMIN');

drop policy if exists kelas_ajaran_baca on public.tb_kelas_ajaran;
create policy kelas_ajaran_baca on public.tb_kelas_ajaran
    for select to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK', 'WALI_KELAS'));

drop policy if exists kelas_ajaran_kelola on public.tb_kelas_ajaran;
create policy kelas_ajaran_kelola on public.tb_kelas_ajaran
    for all to authenticated
    using (public.peran_saya() = 'ADMIN')
    with check (public.peran_saya() = 'ADMIN');

drop policy if exists siswa_kelas_baca on public.tb_siswa_kelas;
create policy siswa_kelas_baca on public.tb_siswa_kelas
    for select to authenticated
    using (public.boleh_akademik() or id_kelas_ajaran in (
        select ka.id_kelas_ajaran from public.tb_kelas_ajaran ka
         where ka.id_wali_kelas = public.guru_saya()));

drop policy if exists siswa_kelas_kelola on public.tb_siswa_kelas;
create policy siswa_kelas_kelola on public.tb_siswa_kelas
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

-- referensi akademik: boleh dibaca semua pengguna terautentikasi
drop policy if exists tahun_ajaran_baca on public.tb_tahun_ajaran;
create policy tahun_ajaran_baca on public.tb_tahun_ajaran
    for select to authenticated using (true);

drop policy if exists tahun_ajaran_kelola on public.tb_tahun_ajaran;
create policy tahun_ajaran_kelola on public.tb_tahun_ajaran
    for all to authenticated
    using (public.peran_saya() = 'ADMIN')
    with check (public.peran_saya() = 'ADMIN');

drop policy if exists status_perilaku_baca on public.tb_status_perilaku;
create policy status_perilaku_baca on public.tb_status_perilaku
    for select to authenticated using (true);

drop policy if exists status_perilaku_kelola on public.tb_status_perilaku;
create policy status_perilaku_kelola on public.tb_status_perilaku
    for all to authenticated
    using (public.peran_saya() = 'ADMIN')
    with check (public.peran_saya() = 'ADMIN');

drop policy if exists jenis_bimbingan_baca on public.tb_jenis_bimbingan;
create policy jenis_bimbingan_baca on public.tb_jenis_bimbingan
    for select to authenticated using (true);

drop policy if exists jenis_bimbingan_kelola on public.tb_jenis_bimbingan;
create policy jenis_bimbingan_kelola on public.tb_jenis_bimbingan
    for all to authenticated
    using (public.peran_saya() = 'ADMIN')
    with check (public.peran_saya() = 'ADMIN');

-- ----------------------------------------------------------- perilaku siswa
drop policy if exists catatan_baca on public.tb_catatan_perilaku;
create policy catatan_baca on public.tb_catatan_perilaku
    for select to authenticated
    using (public.boleh_akademik() or public.siswa_di_kelas_saya(id_siswa));

drop policy if exists catatan_kelola on public.tb_catatan_perilaku;
create policy catatan_kelola on public.tb_catatan_perilaku
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

drop policy if exists status_siswa_baca on public.tb_status_siswa;
create policy status_siswa_baca on public.tb_status_siswa
    for select to authenticated
    using (public.boleh_akademik() or public.siswa_di_kelas_saya(id_siswa));

drop policy if exists status_siswa_kelola on public.tb_status_siswa;
create policy status_siswa_kelola on public.tb_status_siswa
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

-- --------------------------------------------------- bimbingan (rahasia ketat)
drop policy if exists bimbingan_baca on public.tb_bimbingan;
create policy bimbingan_baca on public.tb_bimbingan
    for select to authenticated
    using (public.peran_saya() = 'ADMIN'
           or (public.peran_saya() = 'GURU_BK' and id_guru = public.guru_saya()));

drop policy if exists bimbingan_kelola on public.tb_bimbingan;
create policy bimbingan_kelola on public.tb_bimbingan
    for all to authenticated
    using (public.peran_saya() = 'ADMIN'
           or (public.peran_saya() = 'GURU_BK' and id_guru = public.guru_saya()))
    with check (public.peran_saya() = 'ADMIN'
           or (public.peran_saya() = 'GURU_BK' and id_guru = public.guru_saya()));

-- ------------------------------------------------------------------ sosiometri
drop policy if exists sosiometri_baca on public.tb_sosiometri;
create policy sosiometri_baca on public.tb_sosiometri
    for select to authenticated
    using (public.boleh_akademik() or id_kelas_ajaran in (
        select ka.id_kelas_ajaran from public.tb_kelas_ajaran ka
         where ka.id_wali_kelas = public.guru_saya()));

drop policy if exists sosiometri_kelola on public.tb_sosiometri;
create policy sosiometri_kelola on public.tb_sosiometri
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

drop policy if exists pertanyaan_sosiometri_baca on public.tb_sosiometri_pertanyaan;
create policy pertanyaan_sosiometri_baca on public.tb_sosiometri_pertanyaan
    for select to authenticated using (public.peran_saya() in ('ADMIN', 'GURU_BK', 'WALI_KELAS'));

drop policy if exists pertanyaan_sosiometri_kelola on public.tb_sosiometri_pertanyaan;
create policy pertanyaan_sosiometri_kelola on public.tb_sosiometri_pertanyaan
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

drop policy if exists jawaban_sosiometri_baca on public.tb_sosiometri_jawaban;
create policy jawaban_sosiometri_baca on public.tb_sosiometri_jawaban
    for select to authenticated using (public.peran_saya() in ('ADMIN', 'GURU_BK', 'WALI_KELAS'));

drop policy if exists jawaban_sosiometri_kelola on public.tb_sosiometri_jawaban;
create policy jawaban_sosiometri_kelola on public.tb_sosiometri_jawaban
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

drop policy if exists pilihan_sosiometri_baca on public.tb_sosiometri_pilihan;
create policy pilihan_sosiometri_baca on public.tb_sosiometri_pilihan
    for select to authenticated using (public.peran_saya() in ('ADMIN', 'GURU_BK', 'WALI_KELAS'));

drop policy if exists pilihan_sosiometri_kelola on public.tb_sosiometri_pilihan;
create policy pilihan_sosiometri_kelola on public.tb_sosiometri_pilihan
    for all to authenticated
    using (public.peran_saya() in ('ADMIN', 'GURU_BK'))
    with check (public.peran_saya() in ('ADMIN', 'GURU_BK'));

commit;
