package com.smpn147.bimbingan.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Konfigurasi aplikasi (URL database, pengguna, kata sandi).
 *
 * <p>Urutan pencarian konfigurasi:</p>
 * <ol>
 *   <li>System property {@code bimbingan.config} (path file .properties)</li>
 *   <li>Environment variable {@code SUPABASE_DB_URL}, {@code SUPABASE_DB_USER},
 *       {@code SUPABASE_DB_PASSWORD}</li>
 *   <li>File {@code db.properties} di folder kerja atau {@code config/db.properties}</li>
 * </ol>
 *
 * <p>Kredensial tidak pernah ditulis di dalam kode program.</p>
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

        String url = System.getenv("SUPABASE_DB_URL");
        if (url != null && !url.isBlank()) {
            PROPS.setProperty("db.url", url);
            isiDariEnv("SUPABASE_DB_USER", "db.user");
            isiDariEnv("SUPABASE_DB_PASSWORD", "db.password");
            sumber = "environment variable";
        }

        if (PROPS.getProperty("db.url") == null) {
            for (Path path : kandidatKonfigurasi()) {
                if (Files.isReadable(path)) {
                    muatFile(path);
                    sumber = path.toAbsolutePath().toString();
                    break;
                }
            }
        }
    }

    /**
     * Berkas konfigurasi dicari di beberapa lokasi: folder kerja, lalu folder
     * proyek yang diturunkan dari lokasi kelas aplikasi (target/classes atau
     * build/classes). Ini membuat aplikasi tetap menemukan config walau
     * dijalankan dari folder lain atau lewat NetBeans/Maven.
     */
    private static List<Path> kandidatKonfigurasi() {
        List<Path> kandidat = new ArrayList<>();
        kandidat.add(Paths.get("db.properties"));
        kandidat.add(Paths.get("config", "db.properties"));
        try {
            Path kelas = Paths.get(AppConfig.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            Path folder = Files.isDirectory(kelas) ? kelas : kelas.getParent();
            for (int naik = 0; naik < 5 && folder != null; naik++) {
                kandidat.add(folder.resolve("db.properties"));
                kandidat.add(folder.resolve("config").resolve("db.properties"));
                folder = folder.getParent();
            }
        } catch (Exception ignored) {
            // Lokasi kelas tidak terbaca: pakai kandidat folder kerja saja.
        }
        return kandidat;
    }

    private static void isiDariEnv(String env, String key) {
        String nilai = System.getenv(env);
        if (nilai != null && !nilai.isBlank()) {
            PROPS.setProperty(key, nilai);
        }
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

    /** URL JDBC siap pakai (menerima URI postgresql:// juga). */
    public static String jdbcUrl() {
        load();
        String url = PROPS.getProperty("db.url", "").trim();
        if (url.isEmpty()) {
            throw new IllegalStateException(
                    "Konfigurasi database belum ada. Salin config/db.properties.example "
                            + "menjadi config/db.properties lalu isi kredensial Supabase.");
        }
        if (url.startsWith("jdbc:")) {
            return url;
        }
        if (url.startsWith("postgresql://") || url.startsWith("postgres://")) {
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
            return "jdbc:postgresql://" + tanpaSkema;
        }
        return "jdbc:postgresql://" + url;
    }

    public static String user() {
        load();
        return PROPS.getProperty("db.user", "postgres");
    }

    public static String password() {
        load();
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

    /** Sumber konfigurasi yang sedang dipakai, untuk ditampilkan di status bar. */
    public static String sumberKonfigurasi() {
        load();
        return sumber;
    }

    public static boolean terkonfigurasi() {
        load();
        return PROPS.getProperty("db.url") != null && !PROPS.getProperty("db.url").isBlank();
    }
}
