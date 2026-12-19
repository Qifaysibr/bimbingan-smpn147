# Aplikasi Bimbingan Siswa SMPN 147

Aplikasi desktop **Java Swing + Neon Postgres** untuk bimbingan konseling sekolah:
data siswa, kelas, guru, pencatatan perilaku, bimbingan, sosiometri, diagram
hubungan sosial, dan laporan.

Proyek ini adalah gabungan tiga proyek NetBeans terpisah, dan database-nya
**sudah dimigrasikan dari Supabase ke Neon** (PostgreSQL 18).

---

## 1. Status

| Bagian | Keterangan |
| --- | --- |
| Build | `npm run build` -> `./build.sh` (javac), atau `mvn package` |
| Database | Neon Postgres 18, project `snowy-tooth-45801020`, branch `production`, database `neondb` |
| Skema | 18 tabel + trigger validasi sosiometri + view rekap |
| Login | bcrypt (pgcrypto) pada `public.tb_akun`, role dari `public.tb_user` |
| Koneksi aplikasi | `DATABASE_URL` (endpoint **pooled** `-pooler`) dari `.env.local` |
| Migrasi skema | `DATABASE_URL_UNPOOLED` (endpoint **direct**) |
| Halaman | 10 halaman aktif, semuanya membaca/menulis database |
| Uji otomatis | `npm test` -> 22 uji CRUD, 3 role, audit 10 halaman |

---

## 2. Menjalankan

### Persiapan (sekali)

```bash
./unduh-dependensi.sh      # driver JDBC PostgreSQL ke lib/
neon deploy                # menarik DATABASE_URL dkk ke .env.local
npm run db:migrate         # skema + data demo ke Neon (pakai koneksi direct)
```

### Menjalankan aplikasi

```bash
npm run build
npm start                  # atau ./run.sh
```

Dari NetBeans: **File > Open Project** pada folder ini, lalu Run Project (F6).
`nbactions.xml` sudah menyimpan main class `com.smpn147.bimbingan.App`.

Akun demo (dibuat `sql/02_seed_demo.sql`):

| Email | Kata sandi | Role | Menu yang dibatasi |
| --- | --- | --- | --- |
| admin@bimbingan.test | admin123 | ADMIN | - |
| rina@bimbingan.test | bk12345 | GURU_BK | - |
| siti@bimbingan.test | wali12345 | WALI_KELAS | Data Guru, Bimbingan Siswa |

> Ganti kata sandi akun demo sebelum dipakai di sekolah, misalnya
> `update tb_akun set password_hash = crypt('sandi-baru', gen_salt('bf')) where email = '...';`

### Membuat paket Windows (.exe) tanpa Java

Untuk komputer sekolah yang tidak punya Java, aplikasi bisa dibungkus menjadi
`.exe` yang membawa runtime Java sendiri:

```bash
./tools-exe/buat-exe.sh          # butuh wine + JDK Windows (diunduh otomatis)
JRE_PENUH=1 ./tools-exe/buat-exe.sh   # tanpa wine, pakai JRE lengkap (~146 MB)
```

Hasil di `dist-exe/`:

| Berkas | Isi |
| --- | --- |
| `BimbinganSMPN147/BimbinganSMPN147.exe` | Launcher Windows (dibuat Launch4j) |
| `BimbinganSMPN147/jre/` | Runtime Java 21 khusus Windows, 64-bit (~50 MB hasil jlink) |
| `BimbinganSMPN147/config/db.properties` | Diisi otomatis dari `.env.local` |
| `BimbinganSMPN147-windows-x64.zip` | Paket siap bagikan (~35 MB) |

Pengguna cukup mengekstrak zip lalu klik dua kali `BimbinganSMPN147.exe` —
**tanpa memasang Java**. Folder `jre/` harus tetap di sebelah `.exe`. Aplikasi
masih butuh internet karena database berada di Neon.

Catatan teknis:

- Build dilakukan di Linux: `jpackage` tidak bisa cross-compile ke Windows,
  jadi launcher memakai Launch4j + runtime Windows hasil `jlink` (dijalankan
  lewat wine). Tanpa wine, skrip memakai JRE Windows lengkap dari Adoptium.
- Modul runtime sengaja menyertakan `jdk.crypto.ec`; tanpa itu koneksi TLS ke
  Neon gagal dengan `handshake_failure`.
- `.exe` tidak ditandatangani, jadi Windows SmartScreen bisa memperingatkan
  (`More info` > `Run anyway`).

---

## 3. Konfigurasi koneksi

Aplikasi mencari konfigurasi berurutan:

1. system property `-Dbimbingan.config=/path/db.properties`
2. environment variable `DATABASE_URL`
3. berkas `.env.local` atau `.env` (hasil `neon deploy`)
4. environment variable `SUPABASE_DB_URL` (kompatibilitas versi lama)
5. berkas `config/db.properties` atau `db.properties`

Nilai yang dipakai:

| Variabel | Kegunaan |
| --- | --- |
| `DATABASE_URL` | koneksi pooled (`...-pooler...`), dipakai aplikasi sehari-hari |
| `DATABASE_URL_UNPOOLED` | koneksi langsung, untuk migrasi/`pg_dump` |
| `NEON_BRANCH`, `NEON_BRANCH_ID` | informasi branch Neon |

Menurut panduan Neon: endpoint **pooled** untuk aplikasi yang membuka koneksi
pendek berulang, endpoint **direct** untuk DDL/migrasi. URI `postgresql://`
otomatis diubah aplikasi menjadi `jdbc:postgresql://` dan `sslmode=require`
ditambahkan bila belum ada.

`.env.local` dan `config/db.properties` **tidak di-commit** (lihat `.gitignore`).

---

## 4. Fitur per halaman

| Menu | Isi |
| --- | --- |
| **Dashboard** | 5 kartu statistik, catatan perilaku terbaru, siswa per kelas, siswa perlu perhatian |
| **Data Siswa** | CRUD siswa + penempatan kelas per tahun ajaran, pencarian, dialog detail (profil, perilaku, bimbingan, sosiometri); **Impor Excel/CSV** massal (template, pratinjau, NIS lama diperbarui, kelas dibuat otomatis) |
| **Data Kelas** | CRUD kelas, wali kelas, tahun ajaran; kelas dengan siswa aktif tidak bisa dihapus; tombol **Tahun ajaran aktif** untuk membuat/mengganti tahun ajaran |
| **Data Guru** | CRUD guru/tenaga kependidikan (NIP unik, status aktif) |
| **Status Perilaku** | Master kategori POSITIF / PEMANTAUAN |
| **Pencatatan Perilaku** | Input catatan perilaku + filter kelas/kategori/pencarian |
| **Bimbingan Siswa** | Sesi konseling (rahasia), nomor otomatis `BIM-YYYY-NNN`, hanya Admin & Guru BK |
| **Sosiometri** | CRUD kegiatan dengan **daftar pertanyaan tanpa batas** (masing-masing disukai / tidak disukai), ubah status, rekap disukai/tidak disukai + keterangan (bintang, ditolak, terisolasi) |
| **Vote Sosiometri** | Input pilihan siswa (pemilih, cari teman, centang maksimal sesuai kegiatan), daftar vote tercatat, hapus/kosongkan vote |
| **Vote lewat web** | Siswa mengisi angket sendiri di HP memakai kode pribadi; data langsung masuk ke tabel vote. Tombol **Kode vote web** di halaman Sosiometri untuk membuat, mengganti, dan mencetak kartu kode. Panduan: `web-vote/PANDUAN.md` |
| **Diagram Sosiometri** | Diagram jaringan dari data sungguhan (garis muncul dari vote), zoom, cetak, ekspor PNG |
| **Laporan** | 4 laporan resmi berkop surat + tanda tangan Kepala Sekolah: perilaku, bimbingan, data siswa, rekap sosiometri; filter, ringkasan, cetak, ekspor PDF/CSV |

Ada **4 jenis laporan resmi** pada menu Laporan, semuanya memakai kop resmi
**SMP Negeri 147 Jakarta** (Pemerintah Provinsi DKI Jakarta - Dinas Pendidikan),
tabel yang berpindah halaman otomatis, serta blok tanda tangan **Kepala Sekolah**
bertanggal Jakarta dengan hari, tanggal, bulan, dan tahun saat laporan dicetak:

1. **Laporan Perilaku Siswa** - catatan positif/pemantauan, tindak lanjut, guru.
2. **Laporan Bimbingan Siswa** - sesi konseling, jenis layanan, tujuan, tindak lanjut.
3. **Laporan Data Siswa** - identitas, kelas, status, kontak wali, alamat.
4. **Laporan Rekap Sosiometri** - jumlah dipilih tiap siswa pada satu kegiatan.

Setiap laporan bisa **dicetak ke printer**, **diekspor ke PDF** (A4 landscape,
teks vektor, multi-halaman), atau **diekspor ke CSV**. Nama/NIP Kepala Sekolah dan
baris kop dapat diubah lewat `config/sekolah.properties`
(contoh: `config/sekolah.properties.example`).

Keamanan:

- Kata sandi hanya tersimpan sebagai hash bcrypt (`pgcrypto`), tidak pernah di tabel aplikasi sebagai teks biasa.
- Catatan konseling hanya untuk ADMIN dan GURU_BK; menu disembunyikan untuk WALI_KELAS.
- Semua query memakai `PreparedStatement`.

---

## 5. Struktur proyek

```
bimbingan-smpn147/
├── .neon                        # tautan project/branch Neon (bukan rahasia)
├── tools-exe/buat-exe.sh        # pembuat paket Windows (.exe)
├── neon.ts                      # konfigurasi layanan Neon (dibuat neon init)
├── package.json                 # skrip npm: build/start/test/db:migrate
├── .env.local                   # DATABASE_URL dkk (TIDAK di-commit)
├── build.sh / run.sh / uji-semua.sh / unduh-dependensi.sh
├── pom.xml / nbactions.xml      # Maven + action Run NetBeans
├── lib/postgresql-42.7.4.jar    # driver JDBC
├── sql/
│   ├── 01_schema.sql            # skema Neon (18 tabel, trigger, view)
│   ├── 02_seed_demo.sql         # data contoh + 3 akun (bcrypt)
│   ├── 03_bimbingan_fleksibel.sql  # opsional: bimbingan tanpa guru/jenis
│   ├── 04_sosiometri_vote.sql   # index + view vw_vote_sosiometri (idempotent)
│   ├── 05_vote_web.sql          # kode vote + fungsi & role vote_web untuk web vote
│   ├── 06_sosiometri_suka_tidak.sql # pilihan disukai/tidak disukai + alasan per teman
│   ├── 07_sosiometri_banyak_pertanyaan.sql # banyak pertanyaan per kegiatan
│   └── arsip-supabase/          # skema RLS versi Supabase (referensi)
├── web-vote/                    # web vote siswa (Vercel/Node) + PANDUAN.md
├── docs/tangkapan/              # tangkapan layar tiap halaman
├── tools/                       # DbCrudTest, RoleTest, UiAudit, CapturePages
└── src/main/java/com/smpn147/bimbingan/
    ├── App.java                 # titik masuk
    ├── auth/                    # AuthService (bcrypt), Session
    ├── config/                  # AppConfig (.env.local / db.properties)
    ├── db/                      # Db (koneksi, query, transaksi, pesan galat)
    ├── impor/                   # baca .xlsx/.csv, tulis template .xlsx, impor siswa
    ├── model/                   # record domain
    ├── dao/                     # 8 DAO
    ├── forms/                   # LoginForm, MainShell, pages/
    └── ui/                      # tema, ikon, kartu, diagram
```

---

## 6. Migrasi Supabase -> Neon: apa yang berubah

| Supabase | Neon |
| --- | --- |
| Supabase Auth (`auth.users`, `extensions.crypt`) | `public.tb_akun` (`email` citext, `password_hash` bcrypt) + `tb_user.id_akun` |
| `extensions.crypt(...)` | `crypt(...)` / `gen_salt('bf')` dari pgcrypto di schema `public` |
| 32 policy RLS + `auth.uid()` | tanpa RLS: satu peran server `neondb_owner`, batasan role di aplikasi |
| `SUPABASE_DB_URL` | `DATABASE_URL` (pooled) + `DATABASE_URL_UNPOOLED` (direct) |
| password di config manual | `.env.local` hasil `neon deploy` |

Skema logis lainnya (tabel, trigger validasi sosiometri, view `vw_hasil_sosiometri`)
tetap sama. Berkas Supabase lama disimpan di `sql/arsip-supabase/`.

---

## 7. Uji dan verifikasi

```bash
npm test          # = ./uji-semua.sh
```

1. **DbCrudTest** — 22 operasi insert/update/delete (guru, kelas, siswa + pindah kelas,
   status perilaku, catatan, bimbingan, sosiometri). Data uji dihapus kembali.
2. **RoleTest** — login 3 akun; WALI_KELAS tidak melihat Data Guru dan Bimbingan.
3. **UiAudit** — 10 halaman termuat dan tabelnya berukuran wajar.
4. **CapturePages** — tangkapan layar ke `docs/tangkapan/`.

Bukti koneksi aplikasi yang sedang berjalan:

```sql
select application_name, usename, state
  from pg_stat_activity
 where application_name = 'AplikasiBimbinganSMPN147';
```

---

## 8. Pemecahan masalah

| Gejala | Solusi |
| --- | --- |
| "Konfigurasi database belum ada" | Jalankan `neon deploy` (membuat `.env.local`), atau isi `config/db.properties`. |
| `SCRAM-based authentication ... empty string` | URI `DATABASE_URL` harus memuat user:password. Sudah ditangani versi ini; pastikan memakai build terbaru. |
| "Tidak dapat menghubungi server database" | Cek internet dan `DATABASE_URL`; Neon mensyaratkan TLS (`sslmode=require`). |
| "Tabel belum dibuat" | Jalankan `npm run db:migrate`. |
| "Email atau kata sandi salah" | Data demo belum di-seed; jalankan `npm run db:migrate`. |
| Compute Neon *scale to zero* | Koneksi pertama setelah idle bisa terasa lambat (beberapa detik). Normal. |
| NetBeans: `ClassNotFoundException: ${packageClassName}` | Pastikan `nbactions.xml` ada, lalu tutup-buka proyek. |
| `mvn` tidak ada di terminal | Pakai `./build.sh`/`./run.sh`, atau `/opt/netbeans-*/java/maven/bin/mvn`. |

---

## 9. Pengembangan berikutnya

- [x] Import siswa massal dari Excel/CSV (Data Siswa > Impor Excel).
- [x] Ekspor laporan ke PDF (4 jenis laporan, tanpa pustaka tambahan).
- [x] Pengisian angket sosiometri oleh siswa sendiri (lihat `web-vote/PANDUAN.md`).
- [ ] UI untuk riwayat `tb_status_siswa`.
- [ ] Manajemen pengguna dari dalam aplikasi (sekarang lewat SQL/SQL Editor).
- [ ] Manfaatkan Neon branching: branch `dev` untuk percobaan skema (`neon checkout dev --create`).
