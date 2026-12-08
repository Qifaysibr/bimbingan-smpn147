package com.smpn147.bimbingan.auth;

import com.smpn147.bimbingan.model.Models.Pengguna;

/** Menyimpan pengguna yang sedang login selama aplikasi berjalan. */
public final class Session {

    private static Pengguna pengguna;

    private Session() {
    }

    public static void mulai(Pengguna user) {
        pengguna = user;
    }

    public static Pengguna pengguna() {
        return pengguna;
    }

    public static boolean adaSesi() {
        return pengguna != null;
    }

    public static void akhiri() {
        pengguna = null;
    }
}
