# Aplikasi Bimbingan Siswa SMPN 147

Aplikasi desktop **Java Swing + PostgreSQL (Supabase)** untuk bimbingan konseling
sekolah: data siswa, kelas, guru, pencatatan perilaku, bimbingan, sosiometri,
diagram hubungan sosial, dan laporan.

Proyek ini adalah **gabungan tiga proyek terpisah** yang sebelumnya dibuat
sendiri-sendiri dengan NetBeans, disatukan menjadi satu aplikasi yang berjalan
tanpa error.

---

## 1. Status

| Bagian | Keterangan |
| --- | --- |
| Build | `./build.sh` (javac) atau `mvn package` (Maven NetBeans) |
| Database | Supabase PostgreSQL, 16 tabel, 32 policy RLS, trigger validasi sosiometri |
| Login | Terverifikasi ke `auth.users` (bcrypt) + role dari `tb_user` |
| Halaman | 10 halaman aktif, semuanya membaca/menulis database |
| Uji otomatis | `./uji-semua.sh` -> 22 uji CRUD, 3 role, audit tata letak |

---

## 2. Menjalankan

### Persiapan sekali jalan

```bash
# 1. Driver JDBC (kalau folder lib/ kosong)
./unduh-dependensi.sh

# 2. Isi kredensial Supabase
cp config/db.properties.example config/db.properties
#   lalu edit config/db.properties (host, user, password)

# 3. Skema + data demo (jalankan berurutan di Supabase SQL Editor
#    atau lewat psql)
psql "$SUPABASE_URL" -f sql/01_schema.sql
psql "$SUPABASE_URL" -f sql/02_seed_demo.sql
psql "$SUPABASE_URL" -f sql/03_rls_policies.sql
```

### Menjalankan aplikasi

```bash
./build.sh
./run.sh
```

Dari NetBeans: **File > Open Project** pada folder ini (pom.xml terdeteksi),
lalu Run Project (F6). Berkas `nbactions.xml` sudah menyimpan main class
`com.smpn147.bimbingan.App`, sehingga tombol Run langsung bekerja. Bila NetBeans
masih memakai konfigurasi lama, klik kanan proyek > **Run** sekali lagi, atau
**Set Project Configuration > Customize** untuk memeriksa Main Class.

Akun demo (dibuat oleh `sql/02_seed_demo.sql`):

| Email | Kata sandi | Role | Menu yang dibatasi |
| --- | --- | --- | --- |
| admin@bimbingan.test | admin123 | ADMIN | tidak ada |
| rina@bimbingan.test | bk12345 | GURU_BK | tidak ada |
| siti@bimbingan.test | wali12345 | WALI_KELAS | Data Guru, Bimbingan Siswa |

> Ganti kata sandi akun demo sebelum dipakai di sekolah
> (Supabase Dashboard > Authentication, atau lewat `AuthService.ubahKataSandi`).

---

## 3. Fitur per halaman

| Menu | Isi |
| --- | --- |
| **Dashboard** | 5 kartu statistik, catatan perilaku terbaru, jumlah siswa per kelas, siswa perlu perhatian |
| **Data Siswa** | CRUD siswa + penempatan kelas per tahun ajaran, pencarian, dialog detail (profil, perilaku, bimbingan, sosiometri) |
| **Data Kelas** | CRUD kelas, wali kelas, tahun ajaran; kelas dengan siswa aktif tidak bisa dihapus |
| **Data Guru** | CRUD guru/tenaga kependidikan (NIP unik, status aktif) |
| **Status Perilaku** | Master kategori POSITIF / PEMANTAUAN, bisa dinonaktifkan |
| **Pencatatan Perilaku** | Input catatan perilaku + filter kelas/kategori/pencarian |
| **Bimbingan Siswa** | Sesi konseling (rahasia), nomor otomatis `BIM-YYYY-NNN`, hanya Admin & Guru BK |
| **Sosiometri** | CRUD kegiatan + pertanyaan, ubah status DRAFT/BERLANGSUNG/SELESAI, rekap "dipilih sebanyak" |
| **Diagram Sosiometri** | Diagram jaringan dari data sungguhan, zoom, cetak, ekspor PNG |
| **Laporan** | Filter kelas/kategori/tanggal, ringkasan, cetak tabel, ekspor CSV |

Keamanan data:

- Kata sandi tidak pernah disimpan di tabel aplikasi; verifikasi memakai hash
  bcrypt pada `auth.users` (fungsi `crypt()` dari pgcrypto).
- Catatan konseling (`tb_bimbingan`) hanya untuk ADMIN dan GURU_BK; menu
  disembunyikan untuk WALI_KELAS dan policy RLS menolak aksesnya.
- Semua query memakai `PreparedStatement` (aman dari SQL injection).

---

## 4. Struktur proyek

```
bimbingan-smpn147/
├── build.sh                     # kompilasi tanpa Maven
├── run.sh                       # jalankan aplikasi
├── uji-semua.sh                 # build + 4 rangkaian uji
├── unduh-dependensi.sh          # unduh driver PostgreSQL ke lib/
├── pom.xml                      # Maven (opsional, untuk NetBeans/CI)
├── config/
│   ├── db.properties.example    # contoh konfigurasi koneksi
│   └── db.properties            # kredensial asli (jangan di-commit)
├── lib/postgresql-42.7.4.jar    # driver JDBC
├── sql/
│   ├── 01_schema.sql            # skema Supabase (16 tabel, trigger, view)
│   ├── 02_seed_demo.sql         # data contoh + 3 akun demo
│   └── 03_rls_policies.sql      # 32 policy RLS per role
├── docs/tangkapan/              # tangkapan layar tiap halaman
├── tools/                       # alat uji & dokumentasi
│   ├── DbCrudTest.java          # uji insert/update/delete semua DAO
│   ├── RoleTest.java            # uji login + hak akses menu
│   ├── UiAudit.java             # audit ukuran kartu & tabel
│   └── CapturePages.java        # render halaman ke PNG
└── src/main/java/com/smpn147/bimbingan/
    ├── App.java                 # titik masuk
    ├── auth/                    # Session, AuthService (login Supabase)
    ├── config/                  # AppConfig (baca db.properties)
    ├── db/                      # Db (koneksi, query, transaksi, pesan galat)
    ├── model/                   # record: Guru, Siswa, Kelas, Bimbingan, ...
    ├── dao/                     # 8 DAO: Guru, Siswa, Kelas, Referensi,
    │                            #   CatatanPerilaku, Bimbingan, Sosiometri, Dashboard
    ├── forms/
    │   ├── LoginForm.java       # halaman masuk
    │   ├── MainShell.java       # sidebar + header + area konten
    │   └── pages/               # 10 halaman + CrudPageSupport + detail siswa
    └── ui/                      # tema, ikon, kartu, tabel, diagram, tombol
```

---

## 5. Asal-usul: tiga proyek yang digabung

| Proyek asli | Yang diambil | Menjadi |
| --- | --- | --- |
| `Aplikasi bimbingan siswa -clear-GUI` (Maven) | Tema warna, ikon SVG, kartu, sidebar, header, `GraphPanel`, pola halaman sosiometri/diagram/laporan/detail siswa | `ui/*`, `forms/pages/SosiometriPage`, `DiagramPage`, `LaporanPage`, `SiswaDetailDialog` |
| `sekolah/` (Ant, MySQL) | Form `Login`, `FormDasboard`, `FormDataKelas`, `FormDataSiswa`, logika CRUD pada `chat.txt` | `LoginForm`, `MainShell`, `KelasPage`, `SiswaPage`, seluruh `dao/*` |
| 4 form `kkp.smpn147` (`FormDataGuru`, `FormStatusPerilaku`, `FormPencatatanPerilaku`, `FormBimbinganSiswa`) | Struktur isian tiap form (field, urutan, label) | `GuruPage`, `StatusPerilakuPage`, `PencatatanPage`, `BimbinganPage` |

Perubahan penting dari versi asli:

1. **Semua form ditulis ulang sebagai kode Java biasa** (bukan `.form` GUI
   Builder) agar konsisten satu tema dan tidak rusak saat NetBeans meregenerasi
   kode. Komponen dan alur kerja tetap sama.
2. **Data dummy diganti database Supabase**, mengikuti `supabase_schema_bimbingan_siswa_smpn147.sql`.
3. **Login nyata** memakai Supabase Auth + `tb_user`; sebelumnya form Login belum
   punya logika apa pun.
4. **`Koneksi.java` MySQL diganti `Db.java`** yang membaca kredensial dari file
   konfigurasi, memberi pesan galat yang mudah dipahami, dan mendukung transaksi.

Proyek asli tidak diubah dan tetap berada di folder induk sebagai arsip.

---

## 6. Uji dan verifikasi

```bash
./uji-semua.sh
```

Yang diperiksa:

1. **DbCrudTest** — 22 operasi: insert/update/delete guru, kelas, siswa (+pindah
   kelas), status perilaku, catatan perilaku, bimbingan, sosiometri. Data uji
   dihapus kembali.
2. **RoleTest** — login 3 akun; WALI_KELAS tidak melihat menu Data Guru dan
   Bimbingan, Admin/Guru BK melihat semua.
3. **UiAudit** — semua halaman termuat dan tabelnya berukuran wajar.
4. **CapturePages** — menyimpan tangkapan layar tiap halaman ke `docs/tangkapan/`.

---

## 7. Pemecahan masalah

| Gejala | Penyebab dan solusi |
| --- | --- |
| "Konfigurasi database belum ada" | `config/db.properties` belum dibuat. Salin dari `.example`. |
| "Tidak dapat menghubungi server database" | Internet mati atau host salah. Cek `db.url`. Jika jaringan sekolah memblokir port 5432, pakai Connection Pooling Supabase (port 6543). |
| "Kata sandi database salah" | Perbaiki `db.password` (password database di Dashboard, bukan password akun aplikasi). |
| "Tabel belum dibuat" | Jalankan `sql/01_schema.sql` di Supabase SQL Editor. |
| "Email atau kata sandi salah" | Akun demo belum di-seed; jalankan `sql/02_seed_demo.sql`. |
| Data tidak muncul setelah seeding ulang | Hapus isi cache halaman: logout lalu masuk lagi, atau tekan tombol Tampilkan/Reset. |
| Aplikasi terasa lambat | Setiap operasi membuka koneksi baru. Untuk jaringan lambat, aktifkan Connection Pooler Supabase (port 6543). |
| NetBeans: `ClassNotFoundException: ${packageClassName}` | Berkas `nbactions.xml` hilang atau belum dibaca. Pastikan berkas itu ada di folder proyek (sudah disertakan), lalu tutup-buka proyek di NetBeans. |
| NetBeans: `skip non existing resourceDirectory .../src/main/resources` | Hanya informasi, bukan error. Folder resources memang tidak dipakai. |
| `mvn` tidak ada di terminal | NetBeans membawa Maven sendiri: `/opt/netbeans-*/java/maven/bin/mvn`, atau cukup pakai `./build.sh` dan `./run.sh`. |

---

## 8. Pengembangan berikutnya

- [ ] Import siswa massal dari CSV/Excel.
- [ ] Ekspor laporan ke PDF (butuh pustaka seperti OpenPDF) selain CSV.
- [ ] Pengisian angket sosiometri oleh siswa sendiri (form terpisah).
- [ ] Riwayat perubahan status perilaku (tabel `tb_status_siswa` belum punya UI).
- [ ] Manajemen pengguna dari dalam aplikasi (sekarang lewat Supabase Dashboard).
