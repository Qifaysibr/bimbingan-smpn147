-- ============================================================================
-- MIGRASI: SOSIOMETRI "DISUKAI" DAN "TIDAK DISUKAI" + ALASAN PER TEMAN
--
-- Jalankan SETELAH sql/05_vote_web.sql, sebagai pemilik database:
--   psql "$DATABASE_URL_UNPOOLED" -f sql/06_sosiometri_suka_tidak.sql
-- atau tempel di Neon Console > SQL Editor. Aman dijalankan berulang.
--
-- Konsep:
--   * Satu kegiatan punya dua pertanyaan:
--       POSITIF  -> teman yang disukai
--       NEGATIF  -> teman yang tidak disukai   (boleh tidak dipakai)
--   * Siswa memilih 1..maksimal teman untuk SETIAP pertanyaan.
--   * Setiap teman yang dipilih WAJIB diberi alasan (lewat web vote).
--   * Teman yang sama tidak boleh dipilih sebagai disukai sekaligus tidak disukai.
--
-- Setelah migrasi ini, deploy ulang web vote (vercel --prod) karena format
-- kiriman web berubah.
-- ============================================================================

begin;

-- ---------------------------------------------------------------------------
-- 1. Jenis pertanyaan
-- ---------------------------------------------------------------------------
do $$
begin
    if not exists (select 1 from pg_type where typname = 'jenis_pilihan_sosiometri') then
        create type public.jenis_pilihan_sosiometri as enum ('POSITIF', 'NEGATIF');
    end if;
end;
$$;

alter table public.tb_sosiometri_pertanyaan
    add column if not exists jenis_pilihan public.jenis_pilihan_sosiometri
        not null default 'POSITIF';

comment on column public.tb_sosiometri_pertanyaan.jenis_pilihan is
    'POSITIF = teman yang disukai, NEGATIF = teman yang tidak disukai.';

-- Satu pertanyaan per jenis pada setiap kegiatan.
create unique index if not exists uq_pertanyaan_per_jenis
    on public.tb_sosiometri_pertanyaan (id_sosiometri, jenis_pilihan);

-- ---------------------------------------------------------------------------
-- 2. Aturan: teman yang sama tidak boleh disukai sekaligus tidak disukai
--    oleh siswa yang sama pada kegiatan yang sama.
-- ---------------------------------------------------------------------------
create or replace function public.validate_sosiometri_dua_arah()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    if exists (
        select 1
          from public.tb_sosiometri_jawaban j_baru
          join public.tb_sosiometri_pertanyaan p_baru on p_baru.id_pertanyaan = j_baru.id_pertanyaan
          join public.tb_sosiometri_pertanyaan p_lain
            on p_lain.id_sosiometri = p_baru.id_sosiometri
           and p_lain.id_pertanyaan <> p_baru.id_pertanyaan
          join public.tb_sosiometri_jawaban j_lain
            on j_lain.id_pertanyaan = p_lain.id_pertanyaan
           and j_lain.id_siswa = j_baru.id_siswa
          join public.tb_sosiometri_pilihan sp_lain
            on sp_lain.id_jawaban = j_lain.id_jawaban
           and sp_lain.id_siswa_dipilih = new.id_siswa_dipilih
         where j_baru.id_jawaban = new.id_jawaban
    ) then
        raise exception 'Teman yang sama tidak boleh dipilih sebagai disukai sekaligus tidak disukai';
    end if;
    return new;
end;
$$;

drop trigger if exists trg_validate_sosiometri_dua_arah on public.tb_sosiometri_pilihan;
create trigger trg_validate_sosiometri_dua_arah
before insert or update on public.tb_sosiometri_pilihan
for each row execute function public.validate_sosiometri_dua_arah();

-- ---------------------------------------------------------------------------
-- 3. View: daftar vote lengkap + jenis pilihan (kolom baru di akhir)
-- ---------------------------------------------------------------------------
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
    j.tanggal_jawab,
    p.jenis_pilihan
from public.tb_sosiometri_pilihan sp
join public.tb_sosiometri_jawaban j on j.id_jawaban = sp.id_jawaban
join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
join public.tb_sosiometri so on so.id_sosiometri = p.id_sosiometri
join public.tb_siswa pem on pem.id_siswa = j.id_siswa
join public.tb_siswa tuj on tuj.id_siswa = sp.id_siswa_dipilih;

-- Rekap per siswa: berapa kali disukai dan tidak disukai (siswa yang tidak
-- dipilih siapa pun tetap muncul dengan angka 0, penting untuk melihat
-- siswa yang terisolasi).
create or replace view public.vw_rekap_sosiometri as
select
    so.id_sosiometri,
    s.id_siswa,
    s.nis,
    s.nama_siswa,
    count(sp.id_pilihan) filter (where p.jenis_pilihan = 'POSITIF') as jumlah_disukai,
    count(sp.id_pilihan) filter (where p.jenis_pilihan = 'NEGATIF') as jumlah_tidak_disukai
from public.tb_sosiometri so
join public.tb_siswa_kelas sk
  on sk.id_kelas_ajaran = so.id_kelas_ajaran and sk.status = 'AKTIF'
join public.tb_siswa s on s.id_siswa = sk.id_siswa
left join public.tb_sosiometri_pertanyaan p on p.id_sosiometri = so.id_sosiometri
left join public.tb_sosiometri_jawaban j on j.id_pertanyaan = p.id_pertanyaan
left join public.tb_sosiometri_pilihan sp
  on sp.id_jawaban = j.id_jawaban and sp.id_siswa_dipilih = s.id_siswa
group by so.id_sosiometri, s.id_siswa, s.nis, s.nama_siswa;

-- ---------------------------------------------------------------------------
-- 4. Fungsi web vote versi baru
-- ---------------------------------------------------------------------------

-- Membuka form vote. Bila status OK, "pertanyaan" berupa daftar:
--   [{"id":..,"jenis":"POSITIF"|"NEGATIF","kriteria":..,"teks":..,"maksimal":..}, ...]
create or replace function public.vote_sesi(p_kode text)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_kode text := public.vote_normal_kode(p_kode);
    v record;
    v_pertanyaan jsonb;
    v_teman jsonb;
begin
    if length(v_kode) <> 8 then
        return jsonb_build_object('status', 'KODE_SALAH');
    end if;

    select k.id_kode, k.id_siswa, so.id_sosiometri, so.nama_kegiatan,
           so.status_kegiatan::text as status, so.id_kelas_ajaran,
           s.nama_siswa, kl.nama_kelas
      into v
      from public.tb_sosiometri_kode k
      join public.tb_sosiometri so on so.id_sosiometri = k.id_sosiometri
      join public.tb_siswa s on s.id_siswa = k.id_siswa and s.status_siswa = 'AKTIF'
      join public.tb_siswa_kelas sk on sk.id_siswa = s.id_siswa
           and sk.id_kelas_ajaran = so.id_kelas_ajaran and sk.status = 'AKTIF'
      join public.tb_kelas_ajaran ka on ka.id_kelas_ajaran = so.id_kelas_ajaran
      join public.tb_kelas kl on kl.id_kelas = ka.id_kelas
     where k.kode = v_kode;

    if not found then
        perform pg_sleep(0.4);
        return jsonb_build_object('status', 'KODE_SALAH');
    end if;

    if v.status <> 'BERLANGSUNG' then
        return jsonb_build_object('status', 'DITUTUP', 'kegiatan', v.nama_kegiatan);
    end if;

    select jsonb_agg(jsonb_build_object(
               'id', p.id_pertanyaan,
               'jenis', p.jenis_pilihan,
               'kriteria', p.kriteria,
               'teks', p.pertanyaan,
               'maksimal', p.maksimal_pilihan)
             order by p.jenis_pilihan, p.id_pertanyaan)
      into v_pertanyaan
      from public.tb_sosiometri_pertanyaan p
     where p.id_sosiometri = v.id_sosiometri;

    if v_pertanyaan is null then
        return jsonb_build_object('status', 'DITUTUP', 'kegiatan', v.nama_kegiatan);
    end if;

    update public.tb_sosiometri_kode set terakhir_dibuka_at = now() where id_kode = v.id_kode;

    if exists (select 1
                 from public.tb_sosiometri_jawaban j
                 join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
                where p.id_sosiometri = v.id_sosiometri and j.id_siswa = v.id_siswa) then
        return jsonb_build_object('status', 'SUDAH', 'siswa', v.nama_siswa,
                                  'kegiatan', v.nama_kegiatan);
    end if;

    select coalesce(jsonb_agg(jsonb_build_object('id', s.id_siswa, 'nama', s.nama_siswa)
                              order by s.nama_siswa), '[]'::jsonb)
      into v_teman
      from public.tb_siswa_kelas sk
      join public.tb_siswa s on s.id_siswa = sk.id_siswa and s.status_siswa = 'AKTIF'
     where sk.id_kelas_ajaran = v.id_kelas_ajaran
       and sk.status = 'AKTIF'
       and s.id_siswa <> v.id_siswa;

    return jsonb_build_object(
        'status', 'OK',
        'siswa', v.nama_siswa,
        'kelas', v.nama_kelas,
        'kegiatan', v.nama_kegiatan,
        'pertanyaan', v_pertanyaan,
        'teman', v_teman);
end;
$$;

-- Versi lama (satu daftar pilihan + satu alasan) diganti.
drop function if exists public.vote_kirim(text, bigint[], text);

-- Menyimpan vote. p_jawaban:
--   [{"pertanyaan": <id>, "pilihan": [{"id": <id_siswa>, "alasan": "..."}, ...]}, ...]
-- Semua pertanyaan pada kegiatan wajib dijawab; setiap teman wajib diberi alasan.
create or replace function public.vote_kirim(p_kode text, p_jawaban jsonb)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_kode text := public.vote_normal_kode(p_kode);
    v record;
    q record;
    el jsonb;
    pil jsonb;
    v_id bigint;
    v_alasan text;
    v_ids bigint[];
    v_semua bigint[] := '{}';
    v_jawaban bigint;
    v_label text;
begin
    if length(v_kode) <> 8 then
        return jsonb_build_object('status', 'KODE_SALAH');
    end if;

    select k.id_kode, k.id_siswa, so.id_sosiometri, so.status_kegiatan::text as status,
           so.id_kelas_ajaran, so.nama_kegiatan
      into v
      from public.tb_sosiometri_kode k
      join public.tb_sosiometri so on so.id_sosiometri = k.id_sosiometri
      join public.tb_siswa s on s.id_siswa = k.id_siswa and s.status_siswa = 'AKTIF'
      join public.tb_siswa_kelas sk on sk.id_siswa = s.id_siswa
           and sk.id_kelas_ajaran = so.id_kelas_ajaran and sk.status = 'AKTIF'
     where k.kode = v_kode
       for update of k;

    if not found then
        perform pg_sleep(0.4);
        return jsonb_build_object('status', 'KODE_SALAH');
    end if;
    if v.status <> 'BERLANGSUNG' then
        return jsonb_build_object('status', 'DITUTUP', 'kegiatan', v.nama_kegiatan);
    end if;
    if exists (select 1
                 from public.tb_sosiometri_jawaban j
                 join public.tb_sosiometri_pertanyaan p on p.id_pertanyaan = j.id_pertanyaan
                where p.id_sosiometri = v.id_sosiometri and j.id_siswa = v.id_siswa) then
        return jsonb_build_object('status', 'SUDAH', 'kegiatan', v.nama_kegiatan);
    end if;

    if p_jawaban is null or jsonb_typeof(p_jawaban) <> 'array' then
        return jsonb_build_object('status', 'TIDAK_VALID', 'pesan', 'Data jawaban tidak valid.');
    end if;

    -- Jawaban untuk pertanyaan yang bukan milik kegiatan ini ditolak.
    for el in select * from jsonb_array_elements(p_jawaban) loop
        if jsonb_typeof(el -> 'pertanyaan') <> 'number'
           or not exists (select 1 from public.tb_sosiometri_pertanyaan p
                           where p.id_pertanyaan = (el ->> 'pertanyaan')::bigint
                             and p.id_sosiometri = v.id_sosiometri) then
            return jsonb_build_object('status', 'TIDAK_VALID', 'pesan', 'Data jawaban tidak valid.');
        end if;
    end loop;

    -- Periksa setiap pertanyaan kegiatan.
    for q in select p.id_pertanyaan, p.jenis_pilihan::text as jenis, p.maksimal_pilihan
               from public.tb_sosiometri_pertanyaan p
              where p.id_sosiometri = v.id_sosiometri
              order by p.jenis_pilihan loop
        v_label := case q.jenis when 'NEGATIF' then 'teman yang tidak kamu sukai'
                                else 'teman yang kamu sukai' end;

        select e into el from jsonb_array_elements(p_jawaban) e
         where (e ->> 'pertanyaan')::bigint = q.id_pertanyaan limit 1;
        if el is null or jsonb_typeof(el -> 'pilihan') <> 'array'
           or jsonb_array_length(el -> 'pilihan') = 0 then
            return jsonb_build_object('status', 'TIDAK_VALID',
                                      'pesan', 'Pilih minimal satu ' || v_label || '.');
        end if;
        if jsonb_array_length(el -> 'pilihan') > q.maksimal_pilihan then
            return jsonb_build_object('status', 'TIDAK_VALID',
                'pesan', 'Maksimal ' || q.maksimal_pilihan || ' ' || v_label || '.');
        end if;

        v_ids := '{}';
        for pil in select * from jsonb_array_elements(el -> 'pilihan') loop
            if jsonb_typeof(pil -> 'id') <> 'number' then
                return jsonb_build_object('status', 'TIDAK_VALID', 'pesan', 'Data pilihan tidak valid.');
            end if;
            v_id := (pil ->> 'id')::bigint;
            v_alasan := btrim(coalesce(pil ->> 'alasan', ''));
            if v_id = v.id_siswa then
                return jsonb_build_object('status', 'TIDAK_VALID',
                                          'pesan', 'Kamu tidak boleh memilih dirimu sendiri.');
            end if;
            if v_id = any(v_ids) then
                return jsonb_build_object('status', 'TIDAK_VALID',
                                          'pesan', 'Ada teman yang dipilih dua kali.');
            end if;
            if v_id = any(v_semua) then
                return jsonb_build_object('status', 'TIDAK_VALID',
                    'pesan', 'Teman yang sama tidak boleh dipilih sebagai disukai sekaligus tidak disukai.');
            end if;
            if not exists (select 1 from public.tb_siswa_kelas sk
                            where sk.id_siswa = v_id
                              and sk.id_kelas_ajaran = v.id_kelas_ajaran
                              and sk.status = 'AKTIF') then
                return jsonb_build_object('status', 'TIDAK_VALID',
                                          'pesan', 'Ada pilihan yang bukan teman sekelasmu.');
            end if;
            if char_length(v_alasan) < 3 then
                return jsonb_build_object('status', 'TIDAK_VALID',
                    'pesan', 'Tulis alasan untuk setiap teman yang kamu pilih.');
            end if;
            if char_length(v_alasan) > 300 then
                return jsonb_build_object('status', 'TIDAK_VALID',
                                          'pesan', 'Alasan maksimal 300 karakter.');
            end if;
            v_ids := v_ids || v_id;
        end loop;
        v_semua := v_semua || v_ids;
    end loop;

    -- Semua valid: simpan.
    for q in select p.id_pertanyaan
               from public.tb_sosiometri_pertanyaan p
              where p.id_sosiometri = v.id_sosiometri loop
        select e into el from jsonb_array_elements(p_jawaban) e
         where (e ->> 'pertanyaan')::bigint = q.id_pertanyaan limit 1;

        insert into public.tb_sosiometri_jawaban (id_pertanyaan, id_siswa)
        values (q.id_pertanyaan, v.id_siswa)
        returning id_jawaban into v_jawaban;

        for pil in select * from jsonb_array_elements(el -> 'pilihan') loop
            insert into public.tb_sosiometri_pilihan (id_jawaban, id_siswa_dipilih, alasan_pilihan)
            values (v_jawaban, (pil ->> 'id')::bigint, btrim(pil ->> 'alasan'));
        end loop;
    end loop;

    return jsonb_build_object('status', 'TERSIMPAN');
end;
$$;

revoke all on function public.vote_sesi(text) from public;
revoke all on function public.vote_kirim(text, jsonb) from public;
grant execute on function public.vote_sesi(text) to vote_web;
grant execute on function public.vote_kirim(text, jsonb) to vote_web;
revoke all on public.vw_rekap_sosiometri from vote_web;
revoke all on public.vw_vote_sosiometri from vote_web;

commit;
