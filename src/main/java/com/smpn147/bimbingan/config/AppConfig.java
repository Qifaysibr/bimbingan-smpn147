package com.smpn147.bimbingan.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Konfigurasi koneksi database.
 *
 * <p>Sumber konfigurasi dicari berurutan:</p>
 * <ol>
 *   <li>System property {@code bimbingan.config} (path berkas .properties)</li>
 *   <li>Environment variable {@code DATABASE_URL} (dipakai Neon CLI/agent)</li>
 *   <li>Berkas {@code .env.local} / {@code .env} (hasil {@code neon deploy})</li>
 *   <li>Environment variable {@code SUPABASE_DB_URL} (kompatibilitas versi lama)</li>
 *   <li>Berkas {@code config/db.properties} atau {@code db.properties}</li>
 * </ol>
 *
 * <p>Untuk Neon dipakai {@code DATABASE_URL} (endpoint <em>pooled</em>) karena
 * aplikasi membuka koneksi pendek berulang. Migrasi skema memakai
 * {@link #jdbcUrlDirect()} ({@code DATABASE_URL_UNPOOLED}).</p>
 */
public final class AppConfig {

    private static final Properties PROPS = new Properties();
    private static boolean loaded;
    private static String sumber = "(belum dimuat)";

    private AppConfig() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;

        String dariProperty = System.getProperty("bimbingan.config");
        if (dariProperty != null) {
            muatFile(Paths.get(dariProperty));
        }

        // 1. Environment variable (Neon: DATABASE_URL / DATABASE_URL_UNPOOLED).
        if (isi("DATABASE_URL", "db.url", "environment DATABASE_URL")) {
            isi("DATABASE_URL_UNPOOLED", "db.url.direct", null);
            isi("NEON_BRANCH", "neon.branch", null);
        }

        // 2. Berkas .env.local / .env hasil `neon deploy`.
        if (PROPS.getProperty("db.url") == null) {
            for (Path path : kandidatEnv()) {
                if (muatEnv(path)) {
                    break;
                }
            }
        }

        // 3. Kompatibilitas versi Supabase.
        if (PROPS.getProperty("db.url") == null
                && isi("SUPABASE_DB_URL", "db.url", "environment SUPABASE_DB_URL")) {
            isi("SUPABASE_DB_USER", "db.user", null);
            isi("SUPABASE_DB_PASSWORD", "db.password", null);
        }

        // 4. Berkas properti lama.
        if (PROPS.getProperty("db.url") == null) {
            for (Path path : kandidatProperti()) {
                if (Files.isReadable(path)) {
                    muatFile(path);
                    break;
                }
            }
        }
    }

    /** Salin env var ke PROPS bila ada; mengembalikan true bila terisi. */
    private static boolean isi(String namaEnv, String kunci, String labelSumber) {
        String nilai = System.getenv(namaEnv);
        if (nilai == null || nilai.isBlank()) {
            return false;
        }
        PROPS.setProperty(kunci, nilai.trim());
        if (labelSumber != null) {
            sumber = labelSumber;
        }
        return true;
    }

    private static List<Path> kandidatEnv() {
        List<Path> daftar = new ArrayList<>();
        for (Path akar : akarProyek()) {
            daftar.add(akar.resolve(".env.local"));
            daftar.add(akar.resolve(".env"));
        }
        return daftar;
    }

    private static List<Path> kandidatProperti() {
        List<Path> daftar = new ArrayList<>();
        for (Path akar : akarProyek()) {
            daftar.add(akar.resolve("config").resolve("db.properties"));
            daftar.add(akar.resolve("db.properties"));
        }
        return daftar;
    }

    /**
     * Folder kerja, lalu folder proyek yang diturunkan dari lokasi kelas aplikasi
     * (target/classes atau build/classes) agar konfigurasi tetap ditemukan walau
     * aplikasi dijalankan dari folder lain atau lewat NetBeans/Maven.
     */
    private static List<Path> akarProyek() {
        List<Path> daftar = new ArrayList<>();
        daftar.add(Paths.get("").toAbsolutePath());
        try {
            Path kelas = Paths.get(AppConfig.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            Path folder = Files.isDirectory(kelas) ? kelas : kelas.getParent();
            for (int naik = 0; naik < 5 && folder != null; naik++) {
                daftar.add(folder);
                folder = folder.getParent();
            }
        } catch (Exception ignored) {
            // Lokasi kelas tidak terbaca: pakai folder kerja saja.
        }
        return daftar;
    }

    /** Baca berkas gaya .env (KEY=VALUE, komentar #, nilai boleh dikutip). */
    private static boolean muatEnv(Path path) {
        if (!Files.isReadable(path)) {
            return false;
        }
        Map<String, String> nilai = new LinkedHashMap<>();
        try {
            for (String baris : Files.readAllLines(path)) {
                String bersih = baris.trim();
                if (bersih.isEmpty() || bersih.startsWith("#")) {
                    continue;
                }
                if (bersih.startsWith("export ")) {
                    bersih = bersih.substring(7).trim();
                }
                int sama = bersih.indexOf('=');
                if (sama <= 0) {
                    continue;
                }
                String kunci = bersih.substring(0, sama).trim();
                String isi = bersih.substring(sama + 1).trim();
                if (isi.length() >= 2 && (isi.startsWith("\"") && isi.endsWith("\"")
                        || isi.startsWith("'") && isi.endsWith("'"))) {
                    isi = isi.substring(1, isi.length() - 1);
                }
                nilai.put(kunci, isi);
            }
        } catch (IOException e) {
            return false;
        }
        if (!nilai.containsKey("DATABASE_URL")) {
            return false;
        }
        PROPS.setProperty("db.url", nilai.get("DATABASE_URL"));
        if (nilai.containsKey("DATABASE_URL_UNPOOLED")) {
            PROPS.setProperty("db.url.direct", nilai.get("DATABASE_URL_UNPOOLED"));
        }
        if (nilai.containsKey("NEON_BRANCH")) {
            PROPS.setProperty("neon.branch", nilai.get("NEON_BRANCH"));
        }
        sumber = path.toAbsolutePath().toString();
        return true;
    }

    private static void muatFile(Path path) {
        if (!Files.isReadable(path)) {
            return;
        }
        try (InputStream in = Files.newInputStream(path)) {
            PROPS.load(in);
            sumber = path.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca konfigurasi: " + path, e);
        }
    }

    /** URL JDBC untuk aplikasi (endpoint pooled bila tersedia). */
    public static String jdbcUrl() {
        load();
        return keJdbc(ambilUrl("db.url"));
    }

    /** URL JDBC langsung (tanpa pooler): dipakai untuk migrasi/pg_dump. */
    public static String jdbcUrlDirect() {
        load();
        String langsung = PROPS.getProperty("db.url.direct");
        return keJdbc(langsung != null && !langsung.isBlank() ? langsung : ambilUrl("db.url"));
    }

    private static String ambilUrl(String kunci) {
        String url = PROPS.getProperty(kunci, "").trim();
        if (url.isEmpty()) {
            throw new IllegalStateException(
                    "Konfigurasi database belum ada. Jalankan `neon deploy` (menghasilkan "
                            + ".env.local) atau salin config/db.properties.example menjadi "
                            + "config/db.properties lalu isi kredensial.");
        }
        return url;
    }

    /** Ubah URI postgresql:// menjadi URL JDBC dan simpan user/password-nya. */
    private static String keJdbc(String url) {
        if (url.startsWith("jdbc:")) {
            return url;
        }
        if (!url.startsWith("postgresql://") && !url.startsWith("postgres://")) {
            return "jdbc:postgresql://" + url;
        }
        String tanpaSkema = url.substring(url.indexOf("://") + 3);
        int at = tanpaSkema.lastIndexOf('@');
        if (at >= 0) {
            String kredensial = tanpaSkema.substring(0, at);
            int titikDua = kredensial.indexOf(':');
            if (titikDua >= 0) {
                PROPS.putIfAbsent("db.user", kredensial.substring(0, titikDua));
                PROPS.putIfAbsent("db.password", kredensial.substring(titikDua + 1));
            }
            tanpaSkema = tanpaSkema.substring(at + 1);
        }
        String jdbc = "jdbc:postgresql://" + tanpaSkema;
        // Neon mewajibkan TLS; tambahkan bila belum diminta.
        if (!jdbc.contains("sslmode=")) {
            jdbc += (jdbc.contains("?") ? "&" : "?") + "sslmode=require";
        }
        return jdbc;
    }

    public static String user() {
        load();
        // Pastikan kredensial dari URI sudah diurai sebelum dibaca.
        jdbcUrl();
        return PROPS.getProperty("db.user", "neondb_owner");
    }

    public static String password() {
        load();
        jdbcUrl();
        return PROPS.getProperty("db.password", "");
    }

    /** Lama waktu tunggu koneksi (detik). */
    public static int connectTimeout() {
        load();
        try {
            return Integer.parseInt(PROPS.getProperty("db.connectTimeout", "10"));
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    /** Sumber konfigurasi yang sedang dipakai (ditampilkan di halaman login). */
    public static String sumberKonfigurasi() {
        load();
        return sumber;
    }

    /** Ringkasan untuk status bar: "Neon (pooled)" atau nama berkas. */
    public static String modeKoneksi() {
        load();
        String url = PROPS.getProperty("db.url", "");
        if (url.contains("-pooler")) {
            return "Neon (pooled)";
        }
        if (url.contains("neon.tech")) {
            return "Neon (direct)";
        }
        if (url.contains("supabase")) {
            return "Supabase";
        }
        return "PostgreSQL";
    }

    public static boolean terkonfigurasi() {
        load();
        String url = PROPS.getProperty("db.url");
        return url != null && !url.isBlank();
    }
}
