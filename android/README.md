# Bimbingan SMPN 147 — versi mobile Android

Versi Android dari aplikasi desktop bimbingan siswa SMPN 147 (Java Swing).
Login, dashboard statistik, data siswa, dan pencatatan bimbingan — langsung
ke PostgreSQL (Neon) yang sama memakai driver JDBC `org.postgresql:postgresql:42.7.4`
(murni Java, bisa jalan di Android).

## Struktur

```
android/
├── build.gradle / settings.gradle / gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle                # DATABASE_URL dari .env.local / env var
    ├── proguard-rules.pro          # keep org.postgresql.**
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/smpn147/bimbingan/mobile/
        │   ├── App.java                # Application, inisialisasi Db
        │   ├── db/
        │   │   ├── Db.java             # koneksi JDBC + helper latar belakang
        │   │   └── Repositori.java     # login, statistik, siswa, bimbingan
        │   ├── model/                  # Siswa, Bimbingan
        │   ├── adapter/                # SiswaAdapter, BimbinganAdapter
        │   └── ui/                     # LoginActivity, MainActivity, fragment + form
        └── res/                        # layout, menu, nilai, ikon adaptif
```

## Menyiapkan DATABASE_URL

1. Salin `.env.local` proyek desktop ke root repo (satu folder di atas `android/`).
   `app/build.gradle` membaca baris `DATABASE_URL=...` dari berkas itu, atau
   pakai environment variable `DATABASE_URL` bila berkas tidak ada.
2. Untuk Neon pakai URL **pooled** (`-pooler`) dengan `sslmode=require`.

Kredensial **tidak di-commit** (lihat `android/.gitignore`).

## Migrasi database (sekali)

```bash
psql "$DATABASE_URL_UNPOOLED" -f sql/03_bimbingan_fleksibel.sql
```

Migrasi ini membuat `id_guru` dan `id_jenis_bimbingan` pada `tb_bimbingan`
boleh kosong, karena form bimbingan Android belum mengirim keduanya.
`sql/01_schema.sql` sudah diperbarui untuk pemasangan baru.

## Build

```bash
cd android
./gradlew :app:assembleDebug      # wrapper Gradle diunduh otomatis bila belum ada
```

atau buka folder `android/` di Android Studio (File > Open). Hasil:
`android/app/build/outputs/apk/debug/app-debug.apk`.

Fitur yang sudah ada: login (email + sandi, diverifikasi `crypt()` di database),
dashboard statistik, daftar + cari + tambah/ubah siswa, daftar + cari +
tambah bimbingan (nomor otomatis `BIM-<tahun>-<nnn>`).

## Catatan keamanan

Kredensial database tertanam di dalam APK — hanya untuk pemakaian internal
sekolah, jangan disebarkan ke publik. Untuk produksi, letakkan backend API
di depan database dan jangan kirim kredensial langsung ke perangkat.
