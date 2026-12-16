# Web Vote Sosiometri — Panduan Pemasangan

Siswa mengisi angket sosiometri sendiri lewat HP. Pilihan mereka langsung
masuk ke database Neon yang sama dengan aplikasi BK, jadi langsung tampil di
halaman **Vote Sosiometri**, **Diagram Sosiometri**, dan rekap hasil.

```
Siswa (HP) ──> Web vote (Vercel) ──> Neon Postgres <── Aplikasi BK (desktop/Android)
               role "vote_web":                         role "neondb_owner"
               hanya boleh 2 fungsi
```

## Keamanan singkat

- Setiap siswa punya **kode vote pribadi** (8 huruf/angka) per kegiatan.
- Web masuk ke database memakai role **`vote_web`**. Role ini **tidak bisa**
  membaca tabel apa pun (data siswa, catatan konseling, dll.). Ia hanya boleh
  memanggil `vote_sesi` dan `vote_kirim`.
- Siswa hanya melihat **nama teman sekelasnya**. Tidak ada NIS, rekap, atau
  pilihan teman lain.
- Hanya bisa diisi saat status kegiatan **BERLANGSUNG**, dan **sekali** per siswa.
- Aturan lama tetap dijaga database: tidak boleh memilih diri sendiri, hanya
  teman sekelas, dan tidak boleh melebihi maksimal pilihan.

---

## Langkah 1 — Pasang fitur di database (sekali saja)

Dari folder proyek, jalankan dengan koneksi **direct**, berurutan:

```bash
psql "$DATABASE_URL_UNPOOLED" -f sql/05_vote_web.sql
psql "$DATABASE_URL_UNPOOLED" -f sql/06_sosiometri_suka_tidak.sql
psql "$DATABASE_URL_UNPOOLED" -f sql/07_sosiometri_banyak_pertanyaan.sql
```

Atau buka **Neon Console → SQL Editor**, tempel isi tiap berkas, lalu klik Run.
(`setup-neon-baru.bat` sudah menjalankan semuanya otomatis.)

### Konsep: disukai, tidak disukai, dan alasan

- Satu kegiatan boleh punya **pertanyaan sebanyak apa pun** (kegiatan baru
  otomatis berisi 3 contoh: *Disukai*, *Tidak disukai*, *Teman belajar*).
  Tiap pertanyaan punya kriteria (judul), jenis **disukai** atau **tidak
  disukai**, teks pertanyaan, dan batas jumlah teman. Atur lewat daftar
  pertanyaan di form Sosiometri (Tambah / Ubah / Hapus / Naik / Turun).
- Di web, siswa wajib mengisi **alasan untuk setiap teman** yang dipilih.
- Teman yang sama boleh dipilih di beberapa pertanyaan sejenis (misalnya teman
  belajar sekaligus teman bermain), tetapi tidak boleh disukai sekaligus tidak
  disukai.
- Rekap dan diagram bisa dilihat gabungan atau per pertanyaan. Rekap
  menunjukkan berapa kali tiap siswa disukai / tidak disukai,
  dengan keterangan: *paling disukai (bintang)*, *paling tidak disukai*,
  *ditolak*, *terisolasi (tidak dipilih)*.
- Diagram: panah abu/hijau = disukai (hijau = saling suka), panah merah
  putus-putus = tidak disukai, lingkaran merah = siswa yang hanya ditolak.

## Langkah 2 — Aktifkan login role `vote_web` (sekali saja)

Di **Neon SQL Editor**, jalankan perintah ini dengan sandi acak yang panjang
(minimal 20 karakter, buat sendiri):

```sql
alter role vote_web with login password 'GANTI-dengan-sandi-acak-panjang';
```

> Penting: buat/ubah role ini lewat SQL seperti di atas, **bukan** lewat menu
> *Roles* di Neon Console. Role yang dibuat dari menu itu otomatis mendapat hak
> `neon_superuser` (akses penuh).

Lalu susun alamat koneksinya. Ambil `DATABASE_URL` Anda (yang ada `-pooler`),
lalu ganti bagian `neondb_owner:sandi-lama` menjadi `vote_web:sandi-baru`:

```
postgresql://vote_web:SANDI-BARU@ep-xxxx-pooler.ap-southeast-1.aws.neon.tech/neondb?sslmode=require
```

Kalau sandi mengandung simbol seperti `@ : / ? #`, lebih mudah memakai sandi
huruf+angka saja.

## Langkah 3 — Online-kan web di Vercel (gratis)

1. Buat akun di <https://vercel.com> (bisa masuk pakai akun GitHub).
2. **Add New → Project**, pilih repositori GitHub proyek ini.
3. Di **Root Directory**, pilih folder **`web-vote`**.
4. Di **Environment Variables**, tambahkan:
   - `VOTE_DATABASE_URL` = alamat koneksi `vote_web` dari Langkah 2
5. Klik **Deploy**. Anda akan mendapat alamat, misalnya
   `https://vote-bk-smpn147.vercel.app`.

Uji dengan membuka alamat itu di HP dan memasukkan kode sembarang. Harus muncul
pesan "Kode tidak dikenali".

> **Jangan pernah** memasukkan `DATABASE_URL` milik `neondb_owner` ke Vercel.
> Gunakan hanya koneksi `vote_web`.

### Alternatif: jalankan di komputer/server sekolah

```bash
cd web-vote
npm install
cp .env.example .env.local     # isi VOTE_DATABASE_URL
npm start                      # http://localhost:3000
```

Supaya bisa dibuka HP siswa, komputer itu harus bisa diakses dari jaringan
sekolah atau internet (pakai HTTPS bila lewat internet).

## Langkah 4 — Pakai di kelas

Di aplikasi BK desktop:

1. **Sosiometri** → pilih kegiatan di tabel → klik **Kode vote web**.
2. Isi **Alamat web vote** (dari Langkah 3). Alamat ini disimpan otomatis.
3. Klik **Buat kode siswa**. Setiap siswa aktif di kelas itu akan mendapat kode.
4. Klik **Simpan PDF** untuk menyimpan kartu kode (10 kartu per halaman A4),
   lalu cetak PDF itu seperti biasa. Tombol **Cetak** mengirim langsung ke
   printer. Gunting kartunya, lalu bagikan **satu kartu ke tiap siswa**.
5. Saat siswa siap mengisi, ubah status kegiatan menjadi **BERLANGSUNG**.
6. Pantau kolom **Status** di jendela Kode vote web (klik *Muat ulang*).
   Hasilnya langsung terlihat di **Vote Sosiometri** dan **Diagram Sosiometri**.
7. Selesai? Ubah status menjadi **SELESAI**. Web langsung menolak isian baru.

| Situasi | Yang dilakukan |
| --- | --- |
| Kartu hilang / kode terlihat teman | Pilih siswa → **Ganti kode terpilih** → cetak ulang kartu siswa itu |
| Siswa salah pilih dan ingin mengulang | Hapus vote siswa itu di halaman **Vote Sosiometri**, lalu siswa bisa mengisi lagi dengan kode yang sama |
| Siswa baru masuk kelas | Klik **Buat kode siswa** lagi; hanya siswa yang belum punya kode yang dibuatkan |
| Siswa tidak punya HP | Guru BK tetap bisa memasukkan vote manual di halaman **Vote Sosiometri** |

## Isi folder `web-vote/`

| Berkas | Isi |
| --- | --- |
| `public/index.html` | Halaman siswa (ramah HP): masukkan kode → pilih teman → konfirmasi → selesai |
| `api/sesi.js`, `api/kirim.js` | Fungsi server Vercel |
| `lib/vote.js` | Logika server bersama + pemeriksaan bentuk data |
| `server.js` | Server mandiri untuk uji lokal / server sekolah |
| `vercel.json` | Header keamanan (tidak bisa di-iframe, tidak diindeks Google) |
| `.env.example` | Contoh pengaturan koneksi |

Tautan dengan kode juga didukung: `https://alamat-web/?k=ABCD-EF23` akan mengisi
kode otomatis lalu menghapusnya dari riwayat browser.
