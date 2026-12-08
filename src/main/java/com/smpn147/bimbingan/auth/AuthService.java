package com.smpn147.bimbingan.auth;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.Pengguna;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Autentikasi pengguna.
 *
 * <p>Kata sandi tidak disimpan pada tabel aplikasi. Verifikasi dilakukan terhadap
 * {@code auth.users} milik Supabase Auth memakai fungsi {@code crypt()} (pgcrypto),
 * lalu role diambil dari {@code public.tb_user}.</p>
 */
public final class AuthService {

    /** Hasil login yang gagal karena kredensial, bukan karena gangguan teknis. */
    public static class LoginGagalException extends RuntimeException {

        public LoginGagalException(String message) {
            super(message);
        }
    }

    private AuthService() {
    }

    public static Pengguna login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new LoginGagalException("Email dan kata sandi wajib diisi.");
        }
        String sql = """
                select u.id_user::text as id_user,
                       coalesce(u.username, split_part(a.email, '@', 1)) as username,
                       u.role::text as role,
                       g.nama_guru,
                       g.id_guru
                  from auth.users a
                  join public.tb_user u on u.id_user = a.id
                  join public.tb_guru g on g.id_guru = u.id_guru
                 where lower(a.email) = lower(?)
                   and u.status_akun = 'AKTIF'
                   and a.encrypted_password = extensions.crypt(?, a.encrypted_password)
                 limit 1
                """;
        List<Object[]> hasil = Db.rows(sql, email.trim(), password);
        if (hasil.isEmpty()) {
            throw new LoginGagalException(
                    "Email atau kata sandi salah, atau akun tidak aktif.");
        }
        Object[] r = hasil.get(0);
        return new Pengguna(
                (String) r[0],
                (String) r[1],
                (String) r[2],
                (String) r[3],
                ((Number) r[4]).longValue());
    }

    /** Jumlah akun aktif yang terdaftar (untuk pesan bantuan di halaman login). */
    public static long jumlahAkunAktif() {
        return Db.count("select count(*) from public.tb_user where status_akun = 'AKTIF'");
    }

    /** Ubah kata sandi pengguna (hash bcrypt baru dibuat oleh pgcrypto). */
    public static void ubahKataSandi(String idUser, String sandiBaru) {
        if (sandiBaru == null || sandiBaru.length() < 6) {
            throw new IllegalArgumentException("Kata sandi minimal 6 karakter.");
        }
        try (Connection con = Db.open();
             PreparedStatement ps = con.prepareStatement(
                     "update auth.users set encrypted_password = extensions.crypt(?, "
                             + "extensions.gen_salt('bf')), updated_at = now() where id = ?::uuid")) {
            ps.setString(1, sandiBaru);
            ps.setString(2, idUser);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new Db.DbException(Db.pesanRamah(e), e);
        }
    }

    /** Cek apakah sebuah email terdaftar (dipakai saat memilih akun contoh). */
    public static boolean emailTerdaftar(String email) {
        try (Connection con = Db.open();
             PreparedStatement ps = con.prepareStatement(
                     "select 1 from auth.users where lower(email) = lower(?) limit 1")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new Db.DbException(Db.pesanRamah(e), e);
        }
    }
}
