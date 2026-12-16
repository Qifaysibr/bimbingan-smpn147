package com.smpn147.bimbingan.db;

import com.smpn147.bimbingan.config.AppConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Akses database PostgreSQL (Neon).
 *
 * <p>Koneksi dibuka & ditutup per operasi. Untuk aplikasi desktop dengan
 * pengguna tunggal cara ini sederhana dan aman (tidak ada koneksi menggantung).
 * Semua SQL memakai {@link PreparedStatement} sehingga aman dari SQL injection.</p>
 */
public final class Db {

    /** Kesalahan database yang sudah diberi pesan ramah pengguna. */
    public static class DbException extends RuntimeException {

        public DbException(String message) {
            super(message);
        }

        public DbException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private Db() {
    }

    public static Connection open() throws SQLException {
        // URL diurai lebih dulu agar user/password dari URI sudah tersedia.
        String url = AppConfig.jdbcUrl();
        Properties props = new Properties();
        props.setProperty("user", AppConfig.user());
        props.setProperty("password", AppConfig.password());
        props.setProperty("connectTimeout", String.valueOf(AppConfig.connectTimeout()));
        props.setProperty("loginTimeout", String.valueOf(AppConfig.connectTimeout()));
        props.setProperty("ApplicationName", "AplikasiBimbinganSMPN147");
        return DriverManager.getConnection(url, props);
    }

    /** Uji koneksi; mengembalikan pesan kesalahan atau {@code null} bila berhasil. */
    public static String cekKoneksi() {
        try (Connection con = open()) {
            if (con.isValid(5)) {
                return null;
            }
            return "Koneksi database tidak valid.";
        } catch (SQLException e) {
            return pesanRamah(e);
        } catch (RuntimeException e) {
            return e.getMessage();
        }
    }

    private static PreparedStatement siapkan(Connection con, String sql, Object... args)
            throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
        }
        return ps;
    }

    /** Menjalankan SELECT dan mengembalikan setiap baris sebagai array objek. */
    public static List<Object[]> rows(String sql, Object... args) {
        List<Object[]> hasil = new ArrayList<>();
        try (Connection con = open();
             PreparedStatement ps = siapkan(con, sql, args);
             ResultSet rs = ps.executeQuery()) {
            int kolom = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                Object[] baris = new Object[kolom];
                for (int i = 0; i < kolom; i++) {
                    baris[i] = rs.getObject(i + 1);
                }
                hasil.add(baris);
            }
            return hasil;
        } catch (SQLException e) {
            throw new DbException(pesanRamah(e), e);
        }
    }

    /** Menjalankan SELECT dan mengembalikan setiap baris sebagai map nama kolom -> nilai. */
    public static List<Map<String, Object>> maps(String sql, Object... args) {
        List<Map<String, Object>> hasil = new ArrayList<>();
        try (Connection con = open();
             PreparedStatement ps = siapkan(con, sql, args);
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            int kolom = meta.getColumnCount();
            while (rs.next()) {
                Map<String, Object> baris = new LinkedHashMap<>();
                for (int i = 1; i <= kolom; i++) {
                    baris.put(meta.getColumnLabel(i).toLowerCase(), rs.getObject(i));
                }
                hasil.add(baris);
            }
            return hasil;
        } catch (SQLException e) {
            throw new DbException(pesanRamah(e), e);
        }
    }

    /** INSERT/UPDATE/DELETE; mengembalikan jumlah baris terpengaruh. */
    public static int exec(String sql, Object... args) {
        try (Connection con = open();
             PreparedStatement ps = siapkan(con, sql, args)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(pesanRamah(e), e);
        }
    }

    /** INSERT dengan RETURNING id. */
    public static long insert(String sql, Object... args) {
        try (Connection con = open();
             PreparedStatement ps = siapkan(con, sql, args)) {
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                throw new DbException("Data tersimpan tetapi id tidak dikembalikan database.");
            }
        } catch (SQLException e) {
            throw new DbException(pesanRamah(e), e);
        }
    }

    /** SELECT satu nilai (kolom pertama baris pertama). */
    public static Object value(String sql, Object... args) {
        try (Connection con = open();
             PreparedStatement ps = siapkan(con, sql, args);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getObject(1) : null;
        } catch (SQLException e) {
            throw new DbException(pesanRamah(e), e);
        }
    }

    /** SELECT satu angka; 0 bila kosong. */
    public static long count(String sql, Object... args) {
        Object nilai = value(sql, args);
        return nilai instanceof Number n ? n.longValue() : 0L;
    }

    /** Operasi dalam satu transaksi. */
    public static void withTransaction(SqlWork work) {
        try (Connection con = open()) {
            boolean autoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                work.run(con);
                con.commit();
            } catch (Exception e) {
                con.rollback();
                if (e instanceof RuntimeException re) {
                    throw re;
                }
                throw new DbException(e instanceof SQLException se ? pesanRamah(se)
                        : e.getMessage(), e);
            } finally {
                con.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new DbException(pesanRamah(e), e);
        }
    }

    /** Operasi dalam satu transaksi yang mengembalikan nilai. */
    public static <T> T withTransactionGet(SqlFunction<T> work) {
        final Object[] hasil = new Object[1];
        withTransaction(con -> hasil[0] = work.apply(con));
        @SuppressWarnings("unchecked")
        T nilai = (T) hasil[0];
        return nilai;
    }

    /** Pekerjaan SQL di dalam transaksi. */
    public interface SqlWork {

        void run(Connection con) throws SQLException;
    }

    /** Pekerjaan SQL di dalam transaksi yang mengembalikan nilai. */
    public interface SqlFunction<T> {

        T apply(Connection con) throws SQLException;
    }

    /**
     * Terjemahkan galat SQL menjadi kalimat yang berguna bagi pengguna akhir
     * (jaringan sekolah sering memblokir port 5432, kata sandi sering salah).
     */
    public static String pesanRamah(SQLException e) {
        // Galat di dalam batch: pesan aslinya ada di getNextException().
        if (e instanceof java.sql.BatchUpdateException && e.getNextException() != null) {
            e = e.getNextException();
        }
        String sqlState = e.getSQLState() == null ? "" : e.getSQLState();
        String pesan = e.getMessage() == null ? "" : e.getMessage();

        // RAISE EXCEPTION dari trigger/fungsi database: tampilkan kalimatnya saja.
        if (sqlState.equals("P0001")) {
            String t = pesan.startsWith("ERROR: ") ? pesan.substring(7) : pesan;
            int baris = t.indexOf('\n');
            return baris < 0 ? t.trim() : t.substring(0, baris).trim();
        }

        if (pesan.contains("The connection attempt failed")
                || pesan.contains("Connection refused")
                || pesan.contains("UnknownHostException")
                || pesan.contains("timed out")) {
            return "Tidak dapat menghubungi server database. Periksa koneksi internet "
                    + "dan host pada config/db.properties.";
        }
        if (sqlState.equals("28P01") || pesan.contains("password authentication failed")) {
            return "Kata sandi database salah. Periksa config/db.properties.";
        }
        if (sqlState.equals("3D000")) {
            return "Nama database tidak ditemukan. Periksa database pada DATABASE_URL.";
        }
        if (sqlState.equals("28000")) {
            return "Akses database ditolak. Periksa pengguna pada config/db.properties.";
        }
        if (pesan.contains("uq_kriteria_per_kegiatan")) {
            return "Kriteria pertanyaan tidak boleh sama dalam satu kegiatan.";
        }
        if ((sqlState.equals("42703") || sqlState.equals("42P01") || sqlState.equals("42704"))
                && (pesan.contains("urutan") || pesan.contains("vw_rekap_per_pertanyaan"))) {
            return "Fitur banyak pertanyaan belum dipasang di database. "
                    + "Jalankan sql/07_sosiometri_banyak_pertanyaan.sql di Neon SQL Editor.";
        }
        if ((sqlState.equals("42703") || sqlState.equals("42P01") || sqlState.equals("42704"))
                && (pesan.contains("jenis_pilihan") || pesan.contains("vw_rekap_sosiometri"))) {
            return "Fitur sosiometri disukai/tidak disukai belum dipasang di database. "
                    + "Jalankan sql/06_sosiometri_suka_tidak.sql di Neon SQL Editor.";
        }
        if ((sqlState.equals("42883") || sqlState.equals("42P01"))
                && (pesan.contains("vote_") || pesan.contains("kode_vote")
                    || pesan.contains("tb_sosiometri_kode"))) {
            return "Fitur vote web belum dipasang di database. Jalankan "
                    + "sql/05_vote_web.sql (lihat web-vote/PANDUAN.md).";
        }
        if (sqlState.equals("42P01")) {
            return "Tabel belum dibuat. Jalankan sql/01_schema.sql pada database Neon.";
        }
        if (sqlState.equals("23505") || pesan.contains("duplicate key")) {
            return "Data dengan kunci yang sama sudah ada (NIS/NIP/kode harus unik).";
        }
        if (sqlState.equals("23503") || pesan.contains("violates foreign key")) {
            return "Data ini masih dipakai pada tabel lain sehingga tidak dapat dihapus.";
        }
        if (sqlState.equals("23514") || pesan.contains("violates check constraint")) {
            return "Nilai tidak sesuai aturan database: " + pesan;
        }
        if (sqlState.equals("42501") || pesan.contains("row-level security")) {
            return "Akses ditolak oleh kebijakan keamanan (RLS) database.";
        }
        if (sqlState.equals("22P02")) {
            return "Format data tidak sesuai tipe kolom database.";
        }
        if (pesan.startsWith("ERROR:") && pesan.contains("\n")) {
            return pesan.substring(0, pesan.indexOf('\n'));
        }
        return pesan;
    }

    /** Statement sederhana untuk SQL tanpa parameter (mis. EXPLAIN). */
    static void execRaw(Connection con, String sql) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute(sql);
        }
    }
}
