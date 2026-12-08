#!/usr/bin/env bash
# Menjalankan Aplikasi Bimbingan Siswa SMPN 147.
set -euo pipefail

cd "$(dirname "$0")"

if [ ! -d build/classes/com ]; then
    echo "Aplikasi belum dibangun. Jalankan: ./build.sh" >&2
    exit 1
fi

exec java -cp "build/classes:lib/*" -Dbimbingan.config="$(pwd)/config/db.properties" \
    com.smpn147.bimbingan.App
