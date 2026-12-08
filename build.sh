#!/usr/bin/env bash
# Build Aplikasi Bimbingan Siswa SMPN 147 tanpa Maven (butuh JDK 17+).
set -euo pipefail

cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
    echo "javac tidak ditemukan. Pasang JDK 17 atau lebih baru." >&2
    exit 1
fi

if [ ! -f lib/postgresql-42.7.4.jar ]; then
    echo "Driver PostgreSQL belum ada di lib/. Jalankan: ./unduh-dependensi.sh" >&2
    exit 1
fi

echo "[1/2] Membersihkan folder build..."
rm -rf build/classes
mkdir -p build/classes

echo "[2/2] Mengompilasi sumber..."
find src/main/java -name '*.java' > build/sources.txt
javac -encoding UTF-8 -nowarn -d build/classes -cp lib/postgresql-42.7.4.jar @build/sources.txt

echo "Selesai. Jalankan aplikasi dengan: ./run.sh"
