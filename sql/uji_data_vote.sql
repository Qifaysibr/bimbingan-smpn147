-- ============================================================================
-- DATA UJI WEB VOTE (opsional, mudah dihapus)
-- Membuat 1 kelas uji, 6 siswa uji, 1 kegiatan sosiometri BERLANGSUNG dengan
-- 3 pertanyaan (disukai, tidak disukai, teman belajar),
-- lalu membuat kode vote dan menampilkannya.
-- Butuh sql/06 dan sql/07. Jalankan di Neon Console > SQL Editor.
-- Aman dijalankan ulang.
-- Hapus lagi dengan bagian "HAPUS DATA UJI" di bawah.
-- ============================================================================
do $$
declare
    v_ta bigint;
    v_kelas bigint;
    v_ka bigint;
    v_guru bigint;
    v_so bigint;
    v_siswa bigint;
    r record;
begin
    -- Tahun ajaran aktif (pakai yang ada, atau buat baru)
    select id_tahun_ajaran into v_ta from tb_tahun_ajaran where status_aktif;
    if v_ta is null then
        insert into tb_tahun_ajaran (tahun_mulai, tahun_selesai, semester, status_aktif)
        values (2026, 2027, 'GANJIL', true)
        on conflict (tahun_mulai, tahun_selesai, semester) do update set status_aktif = true
        returning id_tahun_ajaran into v_ta;
    end if;

    -- Guru penanggung jawab: guru pertama (akun admin yang dibuat saat setup)
    select id_guru into v_guru from tb_guru order by id_guru limit 1;
    if v_guru is null then
        raise exception 'Belum ada data guru/akun admin. Jalankan lanjut-setup-neon.bat dulu.';
    end if;

    -- Kelas uji
    insert into tb_kelas (kode_kelas, nama_kelas, tingkat)
    values ('UJI-7A', 'Kelas Uji 7A', 'VII')
    on conflict (kode_kelas) do update set nama_kelas = excluded.nama_kelas
    returning id_kelas into v_kelas;

    insert into tb_kelas_ajaran (id_kelas, id_tahun_ajaran, id_wali_kelas)
    values (v_kelas, v_ta, v_guru)
    on conflict (id_kelas, id_tahun_ajaran) do update set id_wali_kelas = excluded.id_wali_kelas
    returning id_kelas_ajaran into v_ka;

    -- Siswa uji
    for r in select * from (values
        ('UJI001', 'Andi Pratama', 'L'),
        ('UJI002', 'Bunga Lestari', 'P'),
        ('UJI003', 'Cahya Nugraha', 'L'),
        ('UJI004', 'Dinda Maharani', 'P'),
        ('UJI005', 'Eko Saputra', 'L'),
        ('UJI006', 'Fitri Ayuningsih', 'P')
    ) as t(nis, nama, jk)
    loop
        insert into tb_siswa (nis, nama_siswa, jenis_kelamin)
        values (r.nis, r.nama, r.jk::jenis_kelamin)
        on conflict (nis) do update set nama_siswa = excluded.nama_siswa
        returning id_siswa into v_siswa;

        if not exists (select 1 from tb_siswa_kelas
                        where id_siswa = v_siswa and status = 'AKTIF') then
            insert into tb_siswa_kelas (id_siswa, id_kelas_ajaran, tanggal_masuk)
            values (v_siswa, v_ka, current_date)
            on conflict (id_siswa, id_kelas_ajaran) do update set status = 'AKTIF';
        end if;
    end loop;

    -- Kegiatan sosiometri uji (sudah dibuka untuk siswa)
    select id_sosiometri into v_so from tb_sosiometri
     where nama_kegiatan = 'UJI Web Vote' and id_kelas_ajaran = v_ka;
    if v_so is null then
        insert into tb_sosiometri (nama_kegiatan, id_kelas_ajaran, id_guru, tanggal_kegiatan,
                                   status_kegiatan)
        values ('UJI Web Vote', v_ka, v_guru, current_date, 'BERLANGSUNG')
        returning id_sosiometri into v_so;
        null;
    else
        update tb_sosiometri set status_kegiatan = 'BERLANGSUNG' where id_sosiometri = v_so;
    end if;

    -- Tiga pertanyaan contoh (ditambahkan bila belum ada; aman dijalankan ulang)
    insert into tb_sosiometri_pertanyaan (id_sosiometri, kriteria, pertanyaan,
                                          maksimal_pilihan, jenis_pilihan, urutan)
    select v_so, t.kriteria, t.pertanyaan, t.maks, t.jenis::jenis_pilihan_sosiometri, t.urutan
      from (values
        ('Disukai', 'Siapa teman di kelasmu yang paling kamu sukai?', 3, 'POSITIF', 1),
        ('Tidak disukai', 'Siapa teman di kelasmu yang paling tidak kamu sukai?', 2, 'NEGATIF', 2),
        ('Teman belajar', 'Siapa teman yang paling sering kamu ajak belajar bersama?', 3, 'POSITIF', 3)
      ) as t(kriteria, pertanyaan, maks, jenis, urutan)
     where not exists (select 1 from tb_sosiometri_pertanyaan p
                        where p.id_sosiometri = v_so and lower(p.kriteria) = lower(t.kriteria));

    perform vote_buat_kode(v_so);
end;
$$;

-- Daftar kode untuk dicoba di web vote
select k.nama_siswa, substr(k.kode, 1, 4) || '-' || substr(k.kode, 5) as kode_vote, k.sudah_vote
  from vw_kode_vote k
  join tb_sosiometri so on so.id_sosiometri = k.id_sosiometri
 where so.nama_kegiatan = 'UJI Web Vote'
 order by k.nama_siswa;

-- ============================================================================
-- HAPUS DATA UJI (jalankan bagian ini saja bila sudah selesai mencoba)
-- ============================================================================
-- delete from tb_sosiometri where nama_kegiatan = 'UJI Web Vote';
-- delete from tb_siswa_kelas where id_siswa in (select id_siswa from tb_siswa where nis like 'UJI%');
-- delete from tb_siswa where nis like 'UJI%';
-- delete from tb_kelas_ajaran where id_kelas in (select id_kelas from tb_kelas where kode_kelas = 'UJI-7A');
-- delete from tb_kelas where kode_kelas = 'UJI-7A';
