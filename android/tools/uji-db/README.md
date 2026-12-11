# Uji DB tanpa HP

Menjalankan **semua** method `Repositori`/`RepositoriBimbingan` (kode asli) di JVM
desktop terhadap database Neon yang sesungguhnya. Berguna untuk menangkap salah
nama kolom, sintaks SQL, atau masalah JDBC sebelum build APK.

```bash
cd android/tools/uji-db && ./jalankan.sh
```

Butuh: JDK 17+ dan akses jaringan ke Neon. URL diambil dari `DATABASE_URL`
(env) atau `.env.local` di akar repo. Driver pgjdbc **42.7.13** (versi lebih
lama tidak jalan di Android).

Stub di `src/android/...` hanya agar kelas Android bisa dikompilasi di JVM;
tidak dipakai di APK.
