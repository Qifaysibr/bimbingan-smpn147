#!/usr/bin/env bash
# Menjalankan seluruh pemeriksaan: build, uji database, uji role, audit tata letak.
set -euo pipefail

cd "$(dirname "$0")"

CP="build/classes:lib/postgresql-42.7.4.jar"

echo "=== 1. Build ==="
./build.sh

echo
echo "=== 2. Kompilasi alat uji ==="
mkdir -p build/tools
javac -encoding UTF-8 -nowarn -d build/tools -cp "$CP" tools/*.java

echo
echo "=== 3. Uji CRUD database (Supabase) ==="
java -cp "build/tools:$CP" DbCrudTest

echo
echo "=== 4. Uji login dan hak akses role ==="
java -Djava.awt.headless=false -cp "build/tools:$CP" RoleTest

echo
echo "=== 5. Audit tata letak halaman ==="
java -Djava.awt.headless=false -cp "build/tools:$CP" UiAudit

echo
echo "Semua pemeriksaan selesai."
