# Handoff — Bimbingan SMPN 147 (Android mobile)

## Status: BUILD HIJAU di GitHub Actions, SQL sudah cocok dengan DB live

- APK debug terbangun di CI: artifact **app-debug-apk** (±5 MB, retensi 30 hari).
- Workflow: `.github/workflows/build-android.yml`
  (push ke `main` yang menyentuh `android/**`/`sql/**`, atau manual Run workflow).
- Toolchain CI: JDK 17 Temurin + Gradle 8.7 (tanpa `gradlew`/wrapper jar) +
  Android SDK dari image `ubuntu-latest`.

## Yang sudah diverifikasi

- Kompilasi + packaging APK: 11 run CI, terakhir **sukses** (`assembleDebug`).
- Semua SQL mobile dijalankan langsung ke Neon live:
  SELECT (siswa, guru, kelas, tahun ajaran, kelas-ajaran, penempatan,
  bimbingan, perilaku, status, rekap, statistik) + INSERT/UPDATE dalam
  transaksi yang di-rollback → semuanya valid.
- Login end-to-end dengan akun demo: `admin@bimbingan.test / admin123`
  mengembalikan uuid + role ADMIN; sandi salah mengembalikan 0 baris.

## Skema (penting)

- **Kanonik**: `sql/01_schema.sql` (PK uuid pada tb_akun, role di `tb_user`,
  `nama_siswa`/`nama_guru`, `no_telepon_wali`/`no_telepon`, enum
  `tingkat_kelas`/`status_siswa`/`semester_ajaran`). Ini yang dipakai DB live
  dan aplikasi desktop.
- `android/sql/01_schema_mobile.sql` = skema alternatif lama (bigint + kolom
  `role`), **jangan dijalankan**; disimpan hanya sebagai riwayat.
- Catatan: `tb_status_perilaku` tidak punya kolom `poin`; aplikasi mobile
  menurunkan poin dari kategori (POSITIF +5, PEMANTAUAN −5).
- `tb_bimbingan.no_bimbingan` NOT NULL → dibuat otomatis oleh aplikasi mobile.
- Index `uq_satu_penempatan_aktif_per_siswa` → `tempatkanSiswa()` menutup
  penempatan AKTIF lama sebelum menambah yang baru.
- Migrasi opsional: `sql/03_bimbingan_fleksibel.sql` (drop NOT NULL id_guru/
  id_jenis_bimbingan) hanya perlu bila bimbingan boleh dicatat tanpa guru/jenis.

## Konfigurasi CI

- Secret repo `DATABASE_URL` (endpoint pooled Neon) dibaca `app/build.gradle`
  → `BuildConfig.DATABASE_URL`. Nilai dibersihkan dari newline/kutip.
  Secret saat ini mengandung newline di akhir (build menanganinya, tapi
  sebaiknya ditempel ulang tanpa newline).
- Tanpa secret: build tetap sukses, APK tidak bisa konek DB.

## Catatan kompatibilitas Android (penting)

- **pgjdbc wajib >= 42.7.13.** Versi lama memanggil
  `java.lang.management.ManagementFactory` di jalur koneksi; ART tidak punya
  paket itu → `NoClassDefFoundError` tepat saat login. Jangan turunkan versi.
- **DATABASE_URL harus dinormalisasi**: URI Neon `postgresql://user:sandi@host/db`
  diubah `Db.koneksi()` menjadi `jdbc:postgresql://host/db` dan kredensial
  dikirim terpisah (URL-decode). Tanpa ini: `No suitable driver found`.
- **Hati-hati text block Java**: spasi di akhir baris dibuang, jadi
  `select """ + KOLOM` menjadi `selects.` → pakai literal `"select " + KOLOM`.
- Uji cepat tanpa HP: `cd android/tools/uji-db && ./jalankan.sh` menjalankan
  seluruh method repositori (kode asli) ke DB Neon dan melaporkan OK/GAGAL.
- Diuji dengan JVM tanpa modul `java.management`
  (`java --limit-modules java.base,java.sql`): 42.7.4 gagal, 42.7.13 sukses
  konek ke Neon + login role ADMIN.

## Tampilan (Material 3 refresh, pass 1)

- Token warna M3 lengkap: `values/colors.xml` + `values-night/colors.xml`.
- `themes.xml`: skema warna penuh, toolbar style, kartu 20dp, FAB, transisi
  fade antar layar, status/nav bar transparan (semua layout Activity memakai
  `fitsSystemWindows`).
- App bar: `MaterialToolbar` + subjudul per tab (Dashboard, Siswa, ...).
- Item daftar: `item_baris.xml` kartu + avatar inisial + chevron.
- Dashboard: kartu sapaan (jam + tanggal Indonesia), 6 kartu statistik 2 kolom,
  aksi cepat tonal/text button.
- Daftar (siswa/bimbingan/perilaku/kelas/guru): kolom cari M3, empty state
  berilustrasi, ExtendedFAB berlabel.
- Login: blok identitas, kolom filled + ikon, toggle sandi, tombol 56dp.

Belum (pass 2): toolbar di layar form (title saat ini tidak tampil karena
tema NoActionBar), splash screen API 31+, animasi item list, filter chip,
pemeriksaan kontras mode gelap di perangkat.

## Sisa pekerjaan

1. Pasang APK (`app-debug.apk`) di HP dan uji alur nyata (login → CRUD).
2. Bila perlu rilis: tambahkan signing config + `assembleRelease` di workflow.
3. Fitur desktop yang masih beda di mobile: input vote sosiometri sudah ada
   (layar `VoteSosiometriActivity`), tetapi belum ada tabel riwayat vote per
   kegiatan + hapus per baris seperti halaman desktop; belum ada pengguna/role
   management, pengaturan, dan cetak laporan PDF (CSV sudah ada).
