package com.smpn147.bimbingan.mobile.ui;

import android.content.Context;
import android.content.Intent;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/** Ekspor CSV: simpan ke folder app-specific (tanpa izin) + bagikan via FileProvider. */
public final class Csv {
    private Csv() {}

    /** Gabungkan baris (baris pertama = header) menjadi teks CSV dengan escaping. */
    public static String bangun(List<String[]> baris) {
        StringBuilder sb = new StringBuilder();
        for (String[] r : baris) {
            for (int i = 0; i < r.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(escape(r[i] == null ? "" : r[i]));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static String escape(String v) {
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    /** Simpan CSV ke <filesDir>/laporan/. Tidak butuh izin storage. */
    public static File simpan(Context c, String namaFile, String isi) throws IOException {
        File dir = c.getExternalFilesDir("laporan");
        if (dir != null && !dir.exists()) dir.mkdirs();
        File f = new File(dir, namaFile);
        try (FileWriter w = new FileWriter(f)) {
            w.write(isi);
        }
        return f;
    }

    /** Bagikan berkas CSV lewat aplikasi lain (email, Drive, dsb.). */
    public static void bagikan(android.app.Activity a, File f) {
        android.net.Uri uri = FileProvider.getUriForFile(
                a, a.getPackageName() + ".fileprovider", f);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/csv");
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        a.startActivity(Intent.createChooser(i, "Bagikan CSV"));
    }
}
