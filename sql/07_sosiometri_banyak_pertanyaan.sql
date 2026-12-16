-- ============================================================================
-- MIGRASI: BANYAK PERTANYAAN DALAM SATU KEGIATAN SOSIOMETRI
--
-- Jalankan SETELAH sql/06_sosiometri_suka_tidak.sql:
--   psql "$DATABASE_URL_UNPOOLED" -f sql/07_sosiometri_banyak_pertanyaan.sql
-- atau tempel di Neon Console > SQL Editor. Aman dijalankan berulang.
--
-- Perubahan:
--   * Satu kegiatan boleh punya pertanyaan sebanyak apa pun, masing-masing
--     berjenis POSITIF (disukai) atau NEGATIF (tidak disukai), misalnya:
--       1. Teman belajar      (POSITIF)
--       2. Teman bermain      (POSITIF)
--       3. Tidak disukai      (NEGATIF)
--   * Urutan tampil diatur kolom "urutan".
--   * Teman yang sama BOLEH dipilih di beberapa pertanyaan sejenis (misalnya
--     teman belajar sekaligus teman bermain), tetapi TIDAK BOLEH dipilih sebagai
--     disukai sekaligus tidak disukai.
--   * Semua pertanyaan wajib dijawab; setiap teman wajib diberi alasan (web).
-- Setelah migrasi, deploy ulang web vote (vercel --prod).
-- ============================================================================

begin;

drop index if exists public.uq_pertanyaan_per_jenis;

alter table public.tb_sosiometri_pertanyaan
    add column if not exists urutan integer not null default 0;

-- Isi urutan untuk data lama: disukai dulu, lalu tidak disukai, lalu id.
with u as (
    select id_pertanyaan,
           row_number() over (partition by id_sosiometri
                              order by jenis_pilihan, id_pertanyaan) as n
      from public.tb_sosiometri_pertanyaan
)
update public.tb_sosiometri_pertanyaan p
   set urutan = u.n
  from u
 where u.id_pertanyaan = p.id_pertanyaan
   and p.urutan = 0;

create index if not exists idx_pertanyaan_urutan
    on public.tb_sosiometri_pertanyaan (id_sosiometri, urutan);

-- Kriteria jadi judul tiap bagian di web: tidak boleh kembar dalam satu kegiatan.
create unique index if not exists uq_kriteria_per_kegiatan
    on public.tb_sosiometri_pertanyaan (id_sosiometri, lower(kriteria));

-- Aturan dua arah: hanya disukai vs tidak disukai yang bentrok.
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
           and p_lain.jenis_pilihan <> p_baru.jenis_pilihan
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

-- Rekap per pertanyaan (kriteria): siapa dipilih berapa kali di tiap pertanyaan.
create or replace view public.vw_rekap_per_pertanyaan as
select
    p.id_sosiometri,
    p.id_pertanyaan,
    p.urutan,
    p.kriteria,
    p.jenis_pilihan,
    s.id_siswa,
    s.nis,
    s.nama_siswa,
    count(sp.id_pilihan) as jumlah_dipilih
from public.tb_sosiometri_pertanyaan p
join public.tb_sosiometri so on so.id_sosiometri = p.id_sosiometri
join public.tb_siswa_kelas sk
  on sk.id_kelas_ajaran = so.id_kelas_ajaran and sk.status = 'AKTIF'
join public.tb_siswa s on s.id_siswa = sk.id_siswa
left join public.tb_sosiometri_jawaban j on j.id_pertanyaan = p.id_pertanyaan
left join public.tb_sosiometri_pilihan sp
  on sp.id_jawaban = j.id_jawaban and sp.id_siswa_dipilih = s.id_siswa
group by p.id_sosiometri, p.id_pertanyaan, p.urutan, p.kriteria, p.jenis_pilihan,
         s.id_siswa, s.nis, s.nama_siswa;

revoke all on public.vw_rekap_per_pertanyaan from vote_web;

-- ---------------------------------------------------------------------------
-- Fungsi web vote: urut sesuai "urutan", judul = kriteria
-- ---------------------------------------------------------------------------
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
             order by p.urutan, p.id_pertanyaan)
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
    v_suka bigint[] := '{}';      -- semua teman di pertanyaan POSITIF
    v_tidak bigint[] := '{}';     -- semua teman di pertanyaan NEGATIF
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
    for q in select p.id_pertanyaan, p.jenis_pilihan::text as jenis, p.maksimal_pilihan, p.kriteria
               from public.tb_sosiometri_pertanyaan p
              where p.id_sosiometri = v.id_sosiometri
              order by p.urutan, p.id_pertanyaan loop
        v_label := 'teman untuk "' || q.kriteria || '"';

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
            if (q.jenis = 'POSITIF' and v_id = any(v_tidak))
               or (q.jenis = 'NEGATIF' and v_id = any(v_suka)) then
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
        if q.jenis = 'NEGATIF' then
            v_tidak := v_tidak || v_ids;
        else
            v_suka := v_suka || v_ids;
        end if;
    end loop;

    if exists (select 1 from unnest(v_suka) a join unnest(v_tidak) b on a = b) then
        return jsonb_build_object('status', 'TIDAK_VALID',
            'pesan', 'Teman yang sama tidak boleh dipilih sebagai disukai sekaligus tidak disukai.');
    end if;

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

commit;
