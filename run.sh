#!/usr/bin/env bash
# Menjalankan Aplikasi Bimbingan Siswa SMPN 147.
# Konfigurasi database: .env.local (hasil `neon deploy`) atau config/db.properties.
set -euo pipefail

cd "$(dirname "$0")"

if [ ! -d build/classes/com ]; then
    echo "Aplikasi belum dibangun. Jalankan: ./build.sh" >&2
    exit 1
fi

# Konfigurasi dibaca sendiri oleh aplikasi (AppConfig): .env.local / .env /
# config/db.properties. File env TIDAK di-source di sini, karena URL Neon berisi
# '&' yang akan dipotong oleh shell.
if [ -z "${DATABASE_URL:-}" ] && [ ! -f .env.local ] && [ ! -f .env ] \
        && [ ! -f config/db.properties ]; then
    echo "Konfigurasi database belum ada." >&2
    echo "Jalankan 'neon env pull --file .env.local' atau isi config/db.properties." >&2
    exit 1
fi

# Pemisah classpath: ';' di Windows (Git Bash/MSYS/Cygwin), ':' di Linux/macOS.
SEP=":"
case "$(uname -s)" in
    MINGW*|MSYS*|CYGWIN*) SEP=";" ;;
esac

exec java -cp "build/classes${SEP}lib/*" com.smpn147.bimbingan.App
