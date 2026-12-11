package com.smpn147.bimbingan.mobile.ui;

import android.content.Context;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Util tanggal: pemilih tanggal & format tampilan. */
public final class Tanggal {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter FMT_ID =
            DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.forLanguageTag("id-ID"));

    private Tanggal() {}

    public static void pilih(Context c, LocalDate awal, java.util.function.Consumer<LocalDate> hasil) {
        new android.app.DatePickerDialog(c, (dp, y, m, d) ->
                        hasil.accept(LocalDate.of(y, m + 1, d)),
                awal.getYear(), awal.getMonthValue() - 1, awal.getDayOfMonth()).show();
    }

    public static String fmt(LocalDate d) {
        return d == null ? "-" : d.format(FMT);
    }

    /** Format panjang Indonesia: 4 Desember 2026. Menerima YYYY-MM-DD. */
    public static String formatIndonesia(String iso) {
        try {
            return LocalDate.parse(iso).format(FMT_ID);
        } catch (Exception e) {
            return iso == null ? "-" : iso;
        }
    }
}
