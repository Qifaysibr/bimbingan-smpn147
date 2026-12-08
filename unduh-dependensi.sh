#!/usr/bin/env bash
# Mengunduh driver JDBC PostgreSQL ke folder lib/ (butuh koneksi internet).
set -euo pipefail

cd "$(dirname "$0")"
VERSI="42.7.4"
BERKAS="lib/postgresql-${VERSI}.jar"
URL="https://repo1.maven.org/maven2/org/postgresql/postgresql/${VERSI}/postgresql-${VERSI}.jar"

mkdir -p lib

if [ -f "$BERKAS" ]; then
    echo "Driver sudah ada: $BERKAS"
    exit 0
fi

echo "Mengunduh $URL"
if command -v curl >/dev/null 2>&1; then
    curl -fL -o "$BERKAS" "$URL"
elif command -v wget >/dev/null 2>&1; then
    wget -O "$BERKAS" "$URL"
else
    echo "Butuh curl atau wget untuk mengunduh driver." >&2
    exit 1
fi

echo "Selesai: $BERKAS"
