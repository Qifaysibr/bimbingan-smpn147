# Handoff — Bimbingan SMPN 147 (Android mobile)

## Status: DATA + UI + KELOLA KELAS/TA SELESAI (belum dikompilasi)

### Data layer
- sql/01_schema.sql — skema Neon lengkap (guru, akun, siswa, kelas, tahun
  ajaran, kelas-ajaran, penempatan, bimbingan, perilaku, statistik).
- model/Models.java — record Siswa, Guru, Kelas, TahunAjaran, KelasAjaran,
  SiswaKelas, Akun, JenisBimbingan, Bimbingan, StatusPerilaku,
  CatatanPerilaku, Statistik.
- db/Db.java — JDBC Neon; init() dari BuildConfig.DATABASE_URL (kredensial
  TIDAK di resource); sslmode=require otomatis; query/satu/perbarui/sisip*;
  jalankan() background → UI thread.
- db/Repositori.java — login, siswa/kelas/guru CRUD, tahun ajaran
  (+aktifkanTahunAjaran), kelas-ajaran upsert, penempatan.
- db/RepositoriBimbingan.java — bimbingan + perilaku CRUD + statistik.

### UI layer (SELESAI termasuk kelola kelas/TA)
- LoginActivity → MainActivity (bottom-nav 5 tab: Dashboard, Siswa,
  Bimbingan, Perilaku, Kelas).
- DashboardFragment — 6 kartu statistik + Keluar.
- SiswaFragment + SiswaFormActivity — CRUD siswa (hapus ADMIN).
- BimbinganFragment + BimbinganFormActivity — CRUD bimbingan.
- PerilakuFragment + PerilakuFormActivity — CRUD perilaku + warna kategori.
- KelasFragment + KelasFormActivity + KelasDetailActivity + TahunAjaranActivity
  — CRUD kelas, kelola tahun ajaran (aktifkan), penempatan siswa per kelas.
- res: 16 layout, menu, strings/colors/themes Material3.

### Perbaikan yang sudah dilakukan
- DAO lama rusak ditulis ulang dari skema (bukan disalin).
- Kredensial dipindah dari string resource ke BuildConfig (grep bersih).
- 3 lambda expresi diperbaiki menjadi block-lambda (Void return).
- TahunAjaranActivity dihubungkan: aktifkan tahun ajaran menonaktifkan lain.

### Belum (butuh Android Studio / Firebase Studio)
1. Kompilasi APK: open android/ → sync → ./gradlew :app:assembleDebug.
2. Uji end-to-end ke Neon sungguhan.
3. Ekspor CSV/laporan + kelola kelas sudah ADA; sisanya: ikon launcher,
   splash, profil akun.

## Konfigurasi
- DATABASE_URL: android/app/build.gradle membaca ../.env.local (DATABASE_URL=)
  atau env var. sslmode=require ditambahkan Db otomatis.
- Seed: psql "$DATABASE_URL" -f sql/02_seed_demo.sql
