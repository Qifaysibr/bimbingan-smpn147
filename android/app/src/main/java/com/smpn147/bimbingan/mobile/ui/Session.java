package com.smpn147.bimbingan.mobile.ui;

import android.content.Context;
import android.content.SharedPreferences;
import com.smpn147.bimbingan.mobile.model.Models.Akun;

/** Sesi login tersimpan di SharedPreferences. */
public final class Session {
    private static final String PREF = "sesi";

    private Session() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static void simpan(Context c, Akun a) {
        prefs(c).edit()
                .putString("id_akun", a.id())
                .putString("email", a.email())
                .putLong("id_guru", a.idGuru())
                .putString("role", a.role())
                .apply();
    }

    public static boolean masuk(Context c) {
        return prefs(c).contains("id_akun");
    }

    public static String idAkun(Context c) { return prefs(c).getString("id_akun", ""); }
    public static long idGuru(Context c)  { return prefs(c).getLong("id_guru", 0); }
    public static String role(Context c)  { return prefs(c).getString("role", ""); }
    public static String email(Context c) { return prefs(c).getString("email", ""); }

    public static boolean isAdmin(Context c)   { return "ADMIN".equals(role(c)); }
    public static boolean isGuruBk(Context c)  { return "GURU_BK".equals(role(c)); }

    public static void keluar(Context c) {
        prefs(c).edit().clear().apply();
    }
}
