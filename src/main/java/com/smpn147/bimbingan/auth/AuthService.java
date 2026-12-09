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
 * <p>Kata sandi disimpan sebagai hash bcrypt pada {@code public.tb_akun}
 * (dibuat oleh pgcrypto {@code crypt()/gen_salt('bf')}). Verifikasi dilakukan di
 * sisi database dengan membandingkan hash, sehingga kata sandi tidak pernah
 * dibaca atau disimpan aplikasi dalam bentuk teks biasa.</p>
 */
public final class AuthService {

    /** Login gagal karena kredensial, bukan karena gangguan teknis. */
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
                select u.id_akun::text as id_akun,
                       coalesce(u.username, split_part(a.email, '@', 1)) as username,
                       u.role::text as role,
                       g.nama_guru,
                       g.id_guru
                  from public.tb_akun a
                  join public.tb_user u on u.id_akun = a.id_akun
                  join public.tb_guru g on g.id_guru = u.id_guru
                 where lower(a.email) = lower(?)
                   and a.status_akun = 'AKTIF'
                   and u.status_akun = 'AKTIF'
                   and a.password_hash = crypt(?, a.password_hash)
                 limit 1
                """;
        List<Object[]> hasil = Db.rows(sql, email.trim(), password);
        if (hasil.isEmpty()) {
            throw new LoginGagalException(
                    "Email atau kata sandi salah, atau akun tidak aktif.");
        }
        Object[] r = hasil.get(0);
        Pengguna pengguna = new Pengguna(
                (String) r[0],
                (String) r[1],
                (String) r[2],
                (String) r[3],
                ((Number) r[4]).longValue());
        catatMasuk(pengguna.idAkun());
        return pengguna;
    }

    private static void catatMasuk(String idAkun) {
        try {
            Db.exec("update public.tb_akun set terakhir_masuk = now() where id_akun = ?::uuid",
                    idAkun);
        } catch (RuntimeException ignored) {
            // Pencatatan waktu masuk bersifat informatif; kegagalan tidak menggagalkan login.
        }
    }

    /** Jumlah akun aktif yang terdaftar (untuk pesan bantuan di halaman login). */
    public static long jumlahAkunAktif() {
        return Db.count("select count(*) from public.tb_akun where status_akun = 'AKTIF'");
    }

    /** Ubah kata sandi pengguna; hash bcrypt baru dibuat oleh pgcrypto. */
    public static void ubahKataSandi(String idAkun, String sandiBaru) {
        if (sandiBaru == null || sandiBaru.length() < 6) {
            throw new IllegalArgumentException("Kata sandi minimal 6 karakter.");
        }
        try (Connection con = Db.open();
             PreparedStatement ps = con.prepareStatement("""
                     update public.tb_akun
                        set password_hash = crypt(?, gen_salt('bf'))
                      where id_akun = ?::uuid
                     """)) {
            ps.setString(1, sandiBaru);
            ps.setString(2, idAkun);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new Db.DbException(Db.pesanRamah(e), e);
        }
    }

    /** Cek apakah sebuah email terdaftar. */
    public static boolean emailTerdaftar(String email) {
        try (Connection con = Db.open();
             PreparedStatement ps = con.prepareStatement(
                     "select 1 from public.tb_akun where email = ?::citext limit 1")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new Db.DbException(Db.pesanRamah(e), e);
        }
    }
}
