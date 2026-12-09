#!/usr/bin/env bash
# Menjalankan Aplikasi Bimbingan Siswa SMPN 147.
# Konfigurasi database: .env.local (hasil `neon deploy`) atau config/db.properties.
set -euo pipefail

cd "$(dirname "$0")"

if [ ! -d build/classes/com ]; then
    echo "Aplikasi belum dibangun. Jalankan: ./build.sh" >&2
    exit 1
fi

# Muat env Neon bila ada, supaya DATABASE_URL tersedia untuk proses Java.
if [ -f .env.local ]; then
    set -a
    # shellcheck disable=SC1091
    . ./.env.local
    set +a
fi

if [ -z "${DATABASE_URL:-}" ] && [ ! -f config/db.properties ]; then
    echo "Konfigurasi database belum ada." >&2
    echo "Jalankan 'neon deploy' (membuat .env.local) atau isi config/db.properties." >&2
    exit 1
fi

exec java -cp "build/classes:lib/*" com.smpn147.bimbingan.App
