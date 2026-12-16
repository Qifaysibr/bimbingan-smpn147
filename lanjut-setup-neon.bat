@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Lanjutan setup Neon baru - Bimbingan SMPN 147

echo ============================================================
echo  Lanjutan: ambil kredensial project baru + buat tabel
echo ============================================================
echo.

echo [1/3] Mengambil kredensial project sparkling-math-99399237 ke .env.local...
call neon env pull --file .env.local -e DATABASE_URL,DATABASE_URL_UNPOOLED,NEON_BRANCH,NEON_BRANCH_ID
if errorlevel 1 (
  echo       Sesi login mungkin habis. Login ulang dengan akun Neon yang BARU...
  call neon login
  if errorlevel 1 goto gagal
  call neon env pull --file .env.local -e DATABASE_URL,DATABASE_URL_UNPOOLED,NEON_BRANCH,NEON_BRANCH_ID
  if errorlevel 1 goto gagal
)

echo.
echo [2/3] Memeriksa driver Postgres...
if not exist "node_modules\pg" (
  call npm install --no-save --no-audit --no-fund pg
  if errorlevel 1 goto gagal
)

echo.
echo [3/3] Membuat tabel di database baru...
node scripts\migrasi-neon-baru.mjs
if errorlevel 1 goto gagal

echo.
echo ============================================================
echo  SELESAI. Tutup jendela ini lalu kembali ke Claude dan
echo  tulis "sudah".
echo ============================================================
pause
exit /b 0

:gagal
echo.
echo *** Ada langkah yang gagal. Biarkan jendela ini terbuka dan
echo *** beri tahu Claude pesan galat di atas.
pause
exit /b 1
