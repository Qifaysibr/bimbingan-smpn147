@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Setup Neon baru - Bimbingan SMPN 147

echo ============================================================
echo  Pindah database ke project Neon baru
echo  Project : sparkling-math-99399237
echo  Org     : org-billowing-resonance-16410702
echo ============================================================
echo.

where node >nul 2>nul
if errorlevel 1 (
  echo Node.js belum terpasang. Unduh dari https://nodejs.org lalu jalankan lagi berkas ini.
  pause
  exit /b 1
)

echo [1/5] Memasang / memperbarui Neon CLI...
call npm install -g neon@latest --no-audit --no-fund
if errorlevel 1 goto gagal

echo.
echo [2/5] Login Neon. Browser akan terbuka: MASUK DENGAN AKUN NEON YANG BARU.
call neon login
if errorlevel 1 goto gagal

echo.
echo [3/5] Menautkan folder ini ke project baru...
if exist ".neon" (
  move /y ".neon" ".neon.lama" >nul
  echo       Tautan lama disimpan sebagai .neon.lama
)
if exist ".env.local" (
  move /y ".env.local" ".env.local.lama" >nul
  echo       .env.local lama disimpan sebagai .env.local.lama
)
call neon init -y --agent claude-desktop --org-id org-billowing-resonance-16410702 --project-id sparkling-math-99399237
if errorlevel 1 goto gagal
call neon env pull --file .env.local -e DATABASE_URL,DATABASE_URL_UNPOOLED,NEON_BRANCH,NEON_BRANCH_ID
if errorlevel 1 goto gagal

echo.
echo [4/5] Menyiapkan driver Postgres untuk migrasi...
call npm install --no-save --no-audit --no-fund pg
if errorlevel 1 goto gagal

echo.
echo [5/5] Membuat tabel di database baru...
node scripts\migrasi-neon-baru.mjs
if errorlevel 1 goto gagal

echo.
echo ============================================================
echo  SELESAI. Jalankan aplikasi BK dan login dengan akun admin
echo  yang baru saja Anda buat. Tutup jendela ini lalu kembali
echo  ke Claude dan tulis "sudah".
echo ============================================================
pause
exit /b 0

:gagal
echo.
echo *** Ada langkah yang gagal. Biarkan jendela ini terbuka dan
echo *** beri tahu Claude pesan galat di atas.
pause
exit /b 1
