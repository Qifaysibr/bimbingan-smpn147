-- ============================================================================
-- SEED DATA DEMO - Aplikasi Bimbingan Siswa SMPN 147
-- Jalankan setelah 01_schema.sql. Aman dijalankan sekali (ON CONFLICT DO NOTHING).
-- Akun demo (email / password):
--   admin@bimbingan.test  / admin123    -> role ADMIN
--   rina@bimbingan.test   / bk12345     -> role GURU_BK
--   siti@bimbingan.test   / wali12345   -> role WALI_KELAS
-- ============================================================================
begin;

-- ---------------------------------------------------------------- tahun ajaran
insert into public.tb_tahun_ajaran (tahun_mulai, tahun_selesai, semester, status_aktif)
values (2025, 2026, 'GANJIL', true), (2024, 2025, 'GENAP', false)
on conflict do nothing;

-- --------------------------------------------------------------------- master
insert into public.tb_guru (nip, nama_guru, jenis_kelamin, alamat, no_telepon, jabatan)
values
 ('198001102005011001', 'Dra. Rina Wulandari, S.Pd.', 'P', 'Jl. Melati No. 12, Jakarta Selatan', '081234567801', 'Guru BK'),
 ('198203152008011002', 'Dedi Sutrisno, S.Pd.',      'L', 'Jl. Anggrek No. 7, Jakarta Selatan',  '081234567802', 'Guru BK'),
 ('198511202010011003', 'Siti Aminah, S.Pd.',        'P', 'Jl. Kenanga No. 3, Jakarta Timur',    '081234567803', 'Wali Kelas'),
 ('199002142014011004', 'Ahmad Fauzi, S.Pd.',        'L', 'Jl. Mawar No. 9, Depok',              '081234567804', 'Wali Kelas')
on conflict (nip) do nothing;

insert into public.tb_kelas (kode_kelas, nama_kelas, tingkat)
values
 ('VII-A',  'Kelas VII-A',  'VII'),
 ('VIII-A', 'Kelas VIII-A', 'VIII'),
 ('VIII-B', 'Kelas VIII-B', 'VIII'),
 ('IX-A',   'Kelas IX-A',   'IX')
on conflict (kode_kelas) do nothing;

insert into public.tb_status_perilaku (kode_status, nama_status, kategori, deskripsi)
values
 ('SP001', 'Baik',               'POSITIF',    'Menunjukkan perilaku positif dan konsisten'),
 ('SP002', 'Perlu Perhatian',    'PEMANTAUAN', 'Memerlukan pemantauan guru'),
 ('SP003', 'Dalam Pembinaan',    'PEMANTAUAN', 'Sedang mendapatkan pembinaan sekolah'),
 ('SP004', 'Berkembang Positif', 'POSITIF',    'Menunjukkan perkembangan positif')
on conflict (kode_status) do nothing;

insert into public.tb_jenis_bimbingan (nama_jenis, deskripsi)
values
 ('Bimbingan Individu',  'Bimbingan secara perorangan'),
 ('Bimbingan Kelompok',  'Bimbingan secara berkelompok'),
 ('Konseling Individu',  'Konseling perorangan oleh Guru BK'),
 ('Konseling Kelompok',  'Konseling kelompok oleh Guru BK')
on conflict (nama_jenis) do nothing;

-- ------------------------------------------------------------ kelas per tahun
insert into public.tb_kelas_ajaran (id_kelas, id_tahun_ajaran, id_wali_kelas)
select k.id_kelas, t.id_tahun_ajaran, g.id_guru
from public.tb_kelas k
join public.tb_tahun_ajaran t on t.tahun_mulai = 2025 and t.semester = 'GANJIL'
left join public.tb_guru g on g.nip = case k.kode_kelas
        when 'VII-A'  then '198511202010011003'
        when 'VIII-A' then '198511202010011003'
        when 'VIII-B' then '199002142014011004'
        else '199002142014011004' end
on conflict do nothing;

-- ---------------------------------------------------------------------- siswa
insert into public.tb_siswa (nis, nisn, nama_siswa, jenis_kelamin, tempat_lahir,
                             tanggal_lahir, alamat, no_telepon_wali)
values
 ('2210045', '0071234501', 'Aulia Putri Ramadhani', 'P', 'Jakarta',   '2011-03-14', 'Jl. Dahlia No. 4',  '081300000045'),
 ('2210051', '0071234502', 'Bima Saputra',          'L', 'Bogor',     '2011-06-02', 'Jl. Cempaka No. 8','081300000051'),
 ('2210038', '0071234503', 'Citra Lestari',         'P', 'Depok',     '2011-01-21', 'Jl. Flamboyan No. 2','081300000038'),
 ('2210062', '0071234504', 'Dewi Anggraini',        'P', 'Jakarta',   '2011-09-09', 'Jl. Teratai No. 11','081300000062'),
 ('2210044', '0071234505', 'Eka Pratama',           'L', 'Tangerang', '2011-04-17', 'Jl. Seroja No. 5',  '081300000044'),
 ('2210057', '0071234506', 'Fajar Nugroho',         'L', 'Bekasi',    '2011-11-30', 'Jl. Kamboja No. 6', '081300000057'),
 ('2210049', '0071234507', 'Gita Maharani',         'P', 'Jakarta',   '2011-02-08', 'Jl. Melati No. 21', '081300000049'),
 ('2210053', '0071234508', 'Hendra Wijaya',         'L', 'Jakarta',   '2011-07-25', 'Jl. Kenari No. 3',  '081300000053'),
 ('2210060', '0071234509', 'Indah Permata Sari',    'P', 'Depok',     '2011-05-12', 'Jl. Mangga No. 17', '081300000060'),
 ('2210041', '0071234510', 'Joko Susilo',           'L', 'Jakarta',   '2011-08-19', 'Jl. Rambutan No. 9','081300000041'),
 ('2210047', '0071234511', 'Kirana Ayu Lestari',    'P', 'Bogor',     '2011-12-03', 'Jl. Salak No. 14',  '081300000047'),
 ('2210055', '0071234512', 'Lukman Hakim',          'L', 'Jakarta',   '2011-10-28', 'Jl. Durian No. 1',  '081300000055')
on conflict (nis) do nothing;

-- penempatan siswa ke kelas pada tahun ajaran aktif
insert into public.tb_siswa_kelas (id_siswa, id_kelas_ajaran, tanggal_masuk, status)
select s.id_siswa, ka.id_kelas_ajaran, date '2025-07-14', 'AKTIF'
from public.tb_siswa s
join public.tb_kelas_ajaran ka
  on ka.id_kelas = (select id_kelas from public.tb_kelas where kode_kelas = case
        when s.nis in ('2210045','2210051','2210038','2210062','2210044') then 'VIII-A'
        when s.nis in ('2210057','2210049','2210053','2210060')            then 'VIII-B'
        else 'IX-A' end)
where not exists (
    select 1 from public.tb_siswa_kelas x where x.id_siswa = s.id_siswa
);

-- ------------------------------------------------------------ catatan perilaku
insert into public.tb_catatan_perilaku (id_siswa, id_guru, id_status, tanggal_kejadian,
                                        jenis_perilaku, deskripsi, tindak_lanjut)
select s.id_siswa, g.id_guru, sp.id_status, v.tgl, v.jenis, v.desk, v.tindak
from (values
 ('2210045', 'POSITIF',    current_date - 5, 'Membantu teman',      'Aktif membantu teman yang kesulitan belajar.',       'Diapresiasi di kelas'),
 ('2210051', 'PEMANTAUAN', current_date - 6, 'Kedisiplinan',        'Terlambat masuk kelas sebanyak 3 kali.',             'Konseling individu'),
 ('2210038', 'POSITIF',    current_date - 8, 'Prestasi akademik',   'Juara 2 Olimpiade IPA tingkat kecamatan.',           'Diapresiasi di kelas'),
 ('2210062', 'PEMANTAUAN', current_date - 10, 'Tanggung jawab tugas','Tidak mengerjakan tugas selama satu minggu.',        'Panggilan orang tua'),
 ('2210044', 'POSITIF',    current_date - 12, 'Kepemimpinan',        'Menjadi ketua kelompok kerja bakti kelas.',          'Diapresiasi di kelas'),
 ('2210057', 'PEMANTAUAN', current_date - 14, 'Kedisiplinan',        'Sering izin keluar kelas saat jam pelajaran.',       'Pemantauan wali kelas'),
 ('2210049', 'POSITIF',    current_date - 16, 'Kepedulian lingkungan','Membantu menjaga kebersihan lingkungan kelas.',     'Diapresiasi di kelas')
) as v(nis, kategori, tgl, jenis, desk, tindak)
join public.tb_siswa s on s.nis = v.nis
join public.tb_guru g on g.nip = '198001102005011001'
join public.tb_status_perilaku sp on sp.kategori::text = v.kategori and sp.kode_status = case v.kategori
        when 'POSITIF' then 'SP001' else 'SP002' end
where not exists (
    select 1 from public.tb_catatan_perilaku c
     where c.id_siswa = s.id_siswa and c.tanggal_kejadian = v.tgl
);

-- ---------------------------------------------------------------- bimbingan
insert into public.tb_bimbingan (no_bimbingan, id_siswa, id_guru, id_jenis_bimbingan,
                                 tanggal_bimbingan, tujuan_bimbingan, catatan_bimbingan,
                                 hasil_bimbingan, tindak_lanjut)
select v.no, s.id_siswa, g.id_guru, jb.id_jenis_bimbingan, v.tgl, v.tujuan, v.catatan, v.hasil, v.tindak
from (values
 ('BIM-2026-001', '2210051', 'Konseling Individu', current_date - 6, 'Menangani keterlambatan berulang',
  'Siswa mengaku sulit bangun pagi karena membantu orang tua berjualan.', 'Siswa menyusun jadwal tidur dan bangun.', 'Pemantauan 2 minggu'),
 ('BIM-2026-002', '2210045', 'Bimbingan Kelompok', current_date - 25, 'Latihan komunikasi dan kerja sama',
  'Sesi kelompok dengan 8 siswa kelas VIII-A.', 'Siswa lebih percaya diri saat presentasi.', 'Lanjut sesi berikutnya'),
 ('BIM-2026-003', '2210062', 'Konseling Individu', current_date - 10, 'Penanganan tugas tidak dikerjakan',
  'Orang tua diundang untuk berdiskusi mengenai pendampingan belajar.', 'Orang tua bersedia mendampingi belajar harian.', 'Kunjungan rumah')
) as v(no, nis, jenis, tgl, tujuan, catatan, hasil, tindak)
join public.tb_siswa s on s.nis = v.nis
join public.tb_guru g on g.nip = '198001102005011001'
join public.tb_jenis_bimbingan jb on jb.nama_jenis = v.jenis
where not exists (select 1 from public.tb_bimbingan b where b.no_bimbingan = v.no);

-- ---------------------------------------------------------------- sosiometri
insert into public.tb_sosiometri (nama_kegiatan, id_kelas_ajaran, id_guru, tanggal_kegiatan, status_kegiatan)
select 'Sosiometri Kelas VIII-A Ganjil', ka.id_kelas_ajaran, g.id_guru, current_date - 5, 'SELESAI'
from public.tb_kelas_ajaran ka
join public.tb_kelas k on k.id_kelas = ka.id_kelas and k.kode_kelas = 'VIII-A'
join public.tb_guru g on g.nip = '198001102005011001'
where not exists (select 1 from public.tb_sosiometri where nama_kegiatan = 'Sosiometri Kelas VIII-A Ganjil');

insert into public.tb_sosiometri_pertanyaan (id_sosiometri, kriteria, pertanyaan, maksimal_pilihan)
select so.id_sosiometri, 'Teman belajar', 'Siapa teman yang paling sering kamu ajak belajar bersama?', 3
from public.tb_sosiometri so
where so.nama_kegiatan = 'Sosiometri Kelas VIII-A Ganjil'
  and not exists (select 1 from public.tb_sosiometri_pertanyaan p where p.id_sosiometri = so.id_sosiometri);

insert into public.tb_sosiometri_jawaban (id_pertanyaan, id_siswa)
select p.id_pertanyaan, s.id_siswa
from public.tb_sosiometri_pertanyaan p
join public.tb_sosiometri so on so.id_sosiometri = p.id_sosiometri
join public.tb_siswa s on s.nis in ('2210045','2210051','2210038','2210062','2210044')
where so.nama_kegiatan = 'Sosiometri Kelas VIII-A Ganjil'
  and not exists (select 1 from public.tb_sosiometri_jawaban j
                  where j.id_pertanyaan = p.id_pertanyaan and j.id_siswa = s.id_siswa);

insert into public.tb_sosiometri_pilihan (id_jawaban, id_siswa_dipilih, alasan_pilihan)
select j.id_jawaban, t.id_siswa, 'Sering belajar bersama'
from public.tb_sosiometri_jawaban j
join public.tb_siswa r on r.id_siswa = j.id_siswa
join public.tb_siswa t on t.nis = case r.nis
        when '2210045' then '2210038'
        when '2210051' then '2210045'
        when '2210038' then '2210045'
        when '2210062' then '2210038'
        else '2210045' end
where not exists (select 1 from public.tb_sosiometri_pilihan sp
                  where sp.id_jawaban = j.id_jawaban and sp.id_siswa_dipilih = t.id_siswa);

-- --------------------------------------------------------------- akun pengguna
insert into auth.users (id, aud, role, email, encrypted_password, email_confirmed_at,
                        raw_app_meta_data, raw_user_meta_data, created_at, updated_at)
values
 ('11111111-1111-4111-8111-111111111111', 'authenticated', 'authenticated', 'admin@bimbingan.test',
  extensions.crypt('admin123', extensions.gen_salt('bf')), now(),
  '{"provider":"email","providers":["email"]}', '{"nama":"Administrator"}', now(), now()),
 ('22222222-2222-4222-8222-222222222222', 'authenticated', 'authenticated', 'rina@bimbingan.test',
  extensions.crypt('bk12345', extensions.gen_salt('bf')), now(),
  '{"provider":"email","providers":["email"]}', '{"nama":"Rina Wulandari"}', now(), now()),
 ('33333333-3333-4333-8333-333333333333', 'authenticated', 'authenticated', 'siti@bimbingan.test',
  extensions.crypt('wali12345', extensions.gen_salt('bf')), now(),
  '{"provider":"email","providers":["email"]}', '{"nama":"Siti Aminah"}', now(), now())
on conflict (id) do nothing;

insert into public.tb_user (id_user, id_guru, username, role, status_akun)
select v.uid::uuid, g.id_guru, v.username, v.role::public.role_pengguna, 'AKTIF'
from (values
 ('11111111-1111-4111-8111-111111111111', '198203152008011002', 'admin',      'ADMIN'),
 ('22222222-2222-4222-8222-222222222222', '198001102005011001', 'rina.bk',    'GURU_BK'),
 ('33333333-3333-4333-8333-333333333333', '198511202010011003', 'siti.wali',  'WALI_KELAS')
) as v(uid, nip, username, role)
join public.tb_guru g on g.nip = v.nip
where not exists (select 1 from public.tb_user u where u.id_user = v.uid::uuid);

commit;
