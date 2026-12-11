#!/usr/bin/env bash
# Membuat paket Windows (.exe) Aplikasi Bimbingan SMPN 147 yang tidak
# membutuhkan Java terpasang di komputer tujuan.
#
# Hasil: dist-exe/BimbinganSMPN147/  (folder siap kopi/zip)
#        dist-exe/BimbinganSMPN147-windows-x64.zip
#
# Paket berisi:
#   BimbinganSMPN147.exe   -> launcher Windows (dibuat Launch4j)
#   jre/                   -> runtime Java 21 khusus Windows (ukuran ramping)
#   app.jar                -> aplikasi
#   postgresql-42.7.4.jar  -> driver JDBC
#   config/db.properties   -> konfigurasi database (boleh diganti)
#
# Pemakaian:
#   ./tools-exe/buat-exe.sh              # paket ramping (butuh wine utk jlink)
#   JRE_PENUH=1 ./tools-exe/buat-exe.sh  # pakai JRE lengkap (tanpa wine)
#
# Kebutuhan saat build: curl, unzip, jar, javac (JDK 17+), java.
# wine + JDK Windows hanya dipakai untuk memangkas ukuran runtime.
set -euo pipefail

AKAR="$(cd "$(dirname "$0")/.." && pwd)"
CACHE="${CACHE:-$AKAR/.cache-exe}"
KELUAR="$AKAR/dist-exe"
NAMA="BimbinganSMPN147"
VERSI_JAVA="21"
URL_JDK_WIN="https://api.adoptium.net/v3/assets/latest/${VERSI_JAVA}/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse"
URL_JRE_WIN="https://api.adoptium.net/v3/assets/latest/${VERSI_JAVA}/hotspot?architecture=x64&image_type=jre&os=windows&vendor=eclipse"
URL_L4J="https://sourceforge.net/projects/launch4j/files/launch4j-3/3.50/launch4j-3.50-linux-x64.tgz/download"

MODUL="java.base,java.desktop,java.sql,java.naming,java.logging,java.management,java.security.jgss,java.security.sasl,java.transaction.xa,java.xml,jdk.crypto.ec,jdk.crypto.cryptoki,jdk.unsupported"

info() { printf '\n[%s] %s\n' "$1" "$2"; }
gagal() { printf '\nGAGAL: %s\n' "$1" >&2; exit 1; }

unduh() { # unduh <url> <tujuan>
    if [ -s "$2" ]; then
        echo "  pakai cache: $(basename "$2")"
        return
    fi
    echo "  mengunduh $(basename "$2")"
    curl -fL --retry 3 --max-time 900 -o "$2.part" "$1" || gagal "gagal mengunduh $1"
    mv "$2.part" "$2"
}

# --- 0. Periksa perkakas -----------------------------------------------------
info "0/6" "Memeriksa perkakas"
command -v javac >/dev/null || gagal "javac tidak ada. Pasang JDK 17+."
command -v jar   >/dev/null || gagal "jar tidak ada. Pasang JDK 17+."
command -v unzip >/dev/null || gagal "unzip tidak ada."
command -v curl  >/dev/null || gagal "curl tidak ada."
command -v java  >/dev/null || gagal "java tidak ada. Pasang JDK 17+."
[ -f "$AKAR/lib/postgresql-42.7.4.jar" ] || gagal "Driver tidak ada di lib/. Jalankan ./unduh-dependensi.sh"

mkdir -p "$CACHE" "$KELUAR"
PAKAI_WINE=0
if [ -z "${JRE_PENUH:-}" ] && command -v wine >/dev/null 2>&1; then
    PAKAI_WINE=1
fi

# --- 1. Unduh JDK/JRE Windows + Launch4j -------------------------------------
info "1/6" "Menyiapkan JDK Windows dan Launch4j"
if [ "$PAKAI_WINE" = "1" ]; then
    unduh "$URL_JDK_WIN" "$CACHE/jdk-win.zip"
    if [ ! -d "$CACHE/jdk-win" ]; then
        echo "  mengekstrak JDK Windows"
        rm -rf "$CACHE/jdk-win.tmp"
        mkdir -p "$CACHE/jdk-win.tmp"
        unzip -q "$CACHE/jdk-win.zip" -d "$CACHE/jdk-win.tmp"
        mv "$CACHE/jdk-win.tmp"/jdk-* "$CACHE/jdk-win"
        rm -rf "$CACHE/jdk-win.tmp"
    fi
else
    unduh "$URL_JRE_WIN" "$CACHE/jre-win.zip"
    if [ ! -d "$CACHE/jre-win" ]; then
        echo "  mengekstrak JRE Windows"
        rm -rf "$CACHE/jre-win.tmp"
        mkdir -p "$CACHE/jre-win.tmp"
        unzip -q "$CACHE/jre-win.zip" -d "$CACHE/jre-win.tmp"
        mv "$CACHE/jre-win.tmp"/jdk-*-jre "$CACHE/jre-win"
        rm -rf "$CACHE/jre-win.tmp"
    fi
fi

unduh "$URL_L4J" "$CACHE/launch4j.tgz"
if [ ! -d "$CACHE/launch4j" ]; then
    echo "  mengekstrak Launch4j"
    mkdir -p "$CACHE/l4j.tmp"
    tar xzf "$CACHE/launch4j.tgz" -C "$CACHE/l4j.tmp"
    mv "$CACHE/l4j.tmp/launch4j" "$CACHE/launch4j"
    rm -rf "$CACHE/l4j.tmp"
fi

# --- 2. Kompilasi aplikasi ---------------------------------------------------
info "2/6" "Mengompilasi aplikasi (target Java 17)"
rm -rf "$CACHE/classes"
mkdir -p "$CACHE/classes"
find "$AKAR/src/main/java" -name '*.java' > "$CACHE/sources.txt"
javac -encoding UTF-8 -nowarn --release 17 \
      -cp "$AKAR/lib/postgresql-42.7.4.jar" \
      -d "$CACHE/classes" @"$CACHE/sources.txt"

echo "  membuat app.jar"
rm -f "$CACHE/app.jar"
jar --create --file "$CACHE/app.jar" \
    --main-class com.smpn147.bimbingan.App \
    -C "$CACHE/classes" .

# --- 3. Siapkan runtime Windows ---------------------------------------------
info "3/6" "Menyiapkan runtime Windows"
rm -rf "$CACHE/runtime-win"

if [ "$PAKAI_WINE" = "1" ]; then
    echo "  memangkas runtime dengan jlink (via wine)"
    # jalur Windows untuk wine
    MP="Z:$(printf '%s' "$CACHE/jdk-win/jmods" | tr '/' '\\')"
    OUT="Z:$(printf '%s' "$CACHE/runtime-win" | tr '/' '\\')"
    if ! env WINEDEBUG=-all wine "$CACHE/jdk-win/bin/jlink.exe" \
            --module-path "$MP" --add-modules "$MODUL" \
            --strip-debug --no-header-files --no-man-pages --compress=zip-6 \
            --output "$OUT" 2>&1 | grep -viE 'fixme|affinity|warning'; then
        :
    fi
    # verifikasi hasil
    if [ ! -x "$CACHE/runtime-win/bin/java.exe" ] && [ ! -f "$CACHE/runtime-win/bin/java.exe" ]; then
        echo "  jlink gagal, memakai JRE lengkap"
        PAKAI_WINE=0
    else
        # pastikan modul kripto ikut (SSL ke Neon)
        if [ ! -f "$CACHE/runtime-win/lib/security/cacerts" ]; then
            echo "  runtime tidak lengkap, memakai JRE lengkap"
            rm -rf "$CACHE/runtime-win"
            PAKAI_WINE=0
        fi
    fi
fi

if [ "$PAKAI_WINE" = "0" ]; then
    echo "  memakai JRE Windows lengkap"
    rm -rf "$CACHE/runtime-win"
    cp -r "$CACHE/jre-win" "$CACHE/runtime-win"
fi

# --- 4. Rakit folder distribusi ---------------------------------------------
info "4/6" "Merakit folder distribusi"
DIST="$KELUAR/$NAMA"
rm -rf "$DIST"
mkdir -p "$DIST/config"

cp "$CACHE/app.jar" "$DIST/app.jar"
cp "$AKAR/lib/postgresql-42.7.4.jar" "$DIST/postgresql-42.7.4.jar"
cp -r "$CACHE/runtime-win" "$DIST/jre"

# config: pakai .env.local bila ada (agar langsung bisa dipakai), jika tidak
# salin contoh.
if [ -f "$AKAR/.env.local" ]; then
    URL_DB="$(grep -E '^DATABASE_URL=' "$AKAR/.env.local" | head -1 | cut -d= -f2- | tr -d '"' | tr -d "'")"
    if [ -n "$URL_DB" ]; then
        printf 'db.url=%s\ndb.connectTimeout=10\n' "$URL_DB" > "$DIST/config/db.properties"
        echo "  config/db.properties diisi dari .env.local"
    fi
fi
if [ ! -s "$DIST/config/db.properties" ]; then
    cp "$AKAR/config/db.properties.example" "$DIST/config/db.properties"
    echo "  PERHATIAN: config/db.properties masih contoh, isi kredensial Neon."
fi

# --- 5. Buat .exe dengan Launch4j -------------------------------------------
info "5/6" "Membuat $NAMA.exe"
cat > "$DIST/l4j.xml" <<XML
<?xml version="1.0" encoding="UTF-8"?>
<launch4jConfig>
  <dontWrapJar>false</dontWrapJar>
  <headerType>gui</headerType>
  <jar>app.jar</jar>
  <outfile>$NAMA.exe</outfile>
  <errTitle>Aplikasi Bimbingan SMPN 147</errTitle>
  <chdir>.</chdir>
  <priority>normal</priority>
  <stayAlive>false</stayAlive>
  <restartOnCrash>false</restartOnCrash>
  <classPath>
    <mainClass>com.smpn147.bimbingan.App</mainClass>
    <cp>postgresql-42.7.4.jar</cp>
  </classPath>
  <jre>
    <path>jre</path>
    <bundledJre64Bit>true</bundledJre64Bit>
    <bundledJreAsFallback>false</bundledJreAsFallback>
    <minVersion>17</minVersion>
    <jdkPreference>preferJre</jdkPreference>
    <runtimeBits>64</runtimeBits>
  </jre>
</launch4jConfig>
XML

( cd "$DIST" && java -jar "$CACHE/launch4j/launch4j.jar" l4j.xml 2>&1 \
    | grep -vi 'warning\|unsafe' )
[ -f "$DIST/$NAMA.exe" ] || gagal "Launch4j tidak menghasilkan .exe"
rm -f "$DIST/l4j.xml"

cat > "$DIST/CARA-PAKAI.txt" <<'TXT'
Aplikasi Bimbingan Siswa SMPN 147
=================================

Menjalankan
-----------
Klik dua kali BimbinganSMPN147.exe

Java TIDAK perlu dipasang: runtime Java 21 untuk Windows 64-bit sudah
ada di folder jre/ di sebelah .exe. Jangan pindahkan atau hapus folder itu.

Konfigurasi database
--------------------
Sambungan database diatur di:

    config\db.properties

Isinya:

    db.url=jdbc:postgresql://<host>/<database>?sslmode=require
    db.connectTimeout=10

Aplikasi butuh internet karena database berada di Neon (cloud).

Bila muncul pesan "Konfigurasi database belum ada", periksa bahwa berkas
config\db.properties ada di folder yang sama dengan .exe ini.

Akun demo
---------
admin@bimbingan.test / admin123
rina@bimbingan.test  / bk12345
siti@bimbingan.test  / wali12345

Ganti kata sandi sebelum dipakai di sekolah.

Pemecahan masalah
-----------------
- Antivirus/SmartScreen menahan .exe: pilih "More info" > "Run anyway".
  Ini normal untuk .exe tanpa tanda tangan digital.
- "Tidak dapat menghubungi server database": periksa internet dan
  isi config\db.properties.
TXT

# --- 6. Zip ------------------------------------------------------------------
info "6/6" "Membuat berkas zip"
ZIP="$KELUAR/$NAMA-windows-x64.zip"
rm -f "$ZIP"
( cd "$KELUAR" && zip -qr "$NAMA-windows-x64.zip" "$NAMA" )

echo
echo "Selesai."
echo "  Folder : $DIST"
echo "  Zip    : $ZIP"
echo "  Ukuran : $(du -sh "$DIST" | cut -f1) ($(du -sh "$ZIP" | cut -f1) terkompresi)"
