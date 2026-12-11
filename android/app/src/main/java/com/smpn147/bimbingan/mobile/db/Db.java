package com.smpn147.bimbingan.mobile.db;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Koneksi JDBC PostgreSQL (Neon) + eksekusi di latar belakang.
 * WAJIB sslmode=require pada DATABASE_URL.
 */
public final class Db {
    private static final String TAG = "Db";
    private static final ExecutorService EKSEKUTOR = Executors.newFixedThreadPool(4);
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static volatile String urlDatabase;

    private Db() {}

    /** Panggil sekali di Application.onCreate(). URL dari BuildConfig (gradle/.env.local). */
    public static void init() {
        urlDatabase = com.smpn147.bimbingan.mobile.BuildConfig.DATABASE_URL;
    }

    public interface Pemeta<T> { T petakan(ResultSet rs) throws Exception; }
    public interface Tugas<T>  { T jalankan() throws Exception; }
    public interface Selesai<T> { void selesai(T hasil); void gagal(Exception e); }

    public static Connection koneksi() throws Exception {
        String url = urlDatabase;
        if (url == null || url.isBlank())
            throw new IllegalStateException("DATABASE_URL belum dikonfigurasi");
        if (!url.contains("sslmode=")) {
            url += (url.contains("?") ? "&" : "?") + "sslmode=require";
        }
        Class.forName("org.postgresql.Driver");
        return DriverManager.getConnection(url);
    }

    /** SELECT — dipetakan per baris. Jalankan via jalankan() bila dari UI. */
    public static <T> List<T> query(String sql, Pemeta<T> pemeta, Object... params) throws Exception {
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> hasil = new ArrayList<>();
                while (rs.next()) hasil.add(pemeta.petakan(rs));
                return hasil;
            }
        }
    }

    /** SELECT satu baris atau null. */
    public static <T> T satu(String sql, Pemeta<T> pemeta, Object... params) throws Exception {
        List<T> hasil = query(sql, pemeta, params);
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    /** INSERT/UPDATE/DELETE; kembalikan jumlah baris. */
    public static int perbarui(String sql, Object... params) throws Exception {
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, params);
            return ps.executeUpdate();
        }
    }

    /** INSERT ... RETURNING id. */
    public static long sisipKembalikanId(String sql, Object... params) throws Exception {
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            isi(ps, params);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : -1L;
            }
        }
    }

    /** INSERT ... RETURNING teks (mis. crypt hash). */
    public static String sisipKembalikanTeks(String sql, Object... params) throws Exception {
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** Jalankan tugas apa pun di latar belakang; hasil/galat kembali ke UI thread. */
    public static <T> void jalankan(Tugas<T> tugas, Selesai<T> selesai) {
        EKSEKUTOR.execute(() -> {
            try {
                T hasil = tugas.jalankan();
                UI.post(() -> selesai.selesai(hasil));
            } catch (Exception e) {
                Log.e(TAG, "tugas gagal", e);
                UI.post(() -> selesai.gagal(e));
            }
        });
    }

    private static void isi(PreparedStatement ps, Object... params) throws Exception {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }
}
