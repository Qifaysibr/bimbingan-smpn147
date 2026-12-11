#!/usr/bin/env bash
# Menguji SELURUH method Repositori/RepositoriBimbingan terhadap DB Neon asli
# tanpa perlu HP/emulator. Stub android.os/android.util hanya agar bisa
# dikompilasi di JVM desktop.
#
# Pakai:  ./jalankan.sh            (dari folder ini)
#         DB=... ./jalankan.sh     (override URL)
set -euo pipefail
cd "$(dirname "$0")/../../.."          # ke akar repo

JAR_PGJ="${PGJDBC_JAR:-$HOME/.m2/repository/org/postgresql/postgresql/42.7.13/postgresql-42.7.13.jar}"
if [ ! -f "$JAR_PGJ" ]; then
  JAR_PGJ=/tmp/postgresql-42.7.13.jar
  [ -f "$JAR_PGJ" ] || curl -4 -sS -o "$JAR_PGJ" \
    https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.13/postgresql-42.7.13.jar
fi

# DATABASE_URL dari environment atau .env.local di akar repo
if [ -z "${DATABASE_URL:-}" ] && [ -f .env.local ]; then
  set -a; . ./.env.local >/dev/null 2>&1; set +a
fi

OUT=$(mktemp -d)
javac -nowarn -cp "$JAR_PGJ" -d "$OUT" \
  $(find android/app/src/main/java/com/smpn147/bimbingan/mobile/model \
         android/app/src/main/java/com/smpn147/bimbingan/mobile/db -name '*.java') \
  android/tools/uji-db/src/android/os/*.java \
  android/tools/uji-db/src/android/util/*.java \
  android/tools/uji-db/src/com/smpn147/bimbingan/mobile/BuildConfig.java \
  android/tools/uji-db/src/UjiSemua.java
java -cp "$JAR_PGJ:$OUT" UjiSemua
