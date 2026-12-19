package com.smpn147.bimbingan.report;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Identitas sekolah untuk kop surat dan blok tanda tangan laporan cetak.
 *
 * <p>Nilai bawaan sudah berisi data SMP Negeri 147 Jakarta. Bila perlu diubah
 * (misalnya nama Kepala Sekolah baru), salin
 * {@code config/sekolah.properties.example} menjadi {@code config/sekolah.properties}
 * lalu sesuaikan isinya. Berkas itu dibaca otomatis saat aplikasi dijalankan.</p>
 */
public final class IdentitasSekolah {

    private static final Properties PROPS = new Properties();
    private static boolean dimuat;

    private IdentitasSekolah() {
    }

    private static synchronized void muat() {
        if (dimuat) {
            return;
        }
        dimuat = true;
        String dariProperty = System.getProperty("bimbingan.sekolah");
        if (dariProperty != null && !dariProperty.isBlank()) {
            baca(Paths.get(dariProperty));
            return;
        }
        for (Path kandidat : kandidatBerkas()) {
            if (Files.isReadable(kandidat)) {
                baca(kandidat);
                return;
            }
        }
    }

    private static Path[] kandidatBerkas() {
        Path kerja = Paths.get("").toAbsolutePath();
        Path kelas = null;
        try {
            Path lokasi = Paths.get(IdentitasSekolah.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            kelas = Files.isDirectory(lokasi) ? lokasi : lokasi.getParent();
        } catch (Exception ignored) {
            // Lokasi kelas tidak terbaca: cukup folder kerja.
        }
        return new Path[]{
            kerja.resolve("config").resolve("sekolah.properties"),
            kerja.resolve("sekolah.properties"),
            kelas == null ? kerja.resolve("config").resolve("sekolah.properties")
                    : kelas.resolve("config").resolve("sekolah.properties")
        };
    }

    private static void baca(Path berkas) {
        try (InputStream in = Files.newInputStream(berkas)) {
            PROPS.load(in);
        } catch (IOException e) {
            System.err.println("Identitas sekolah tidak terbaca: " + berkas
                    + " (" + e.getMessage() + "), memakai nilai bawaan.");
        }
    }

    private static String ambil(String kunci, String bawaan) {
        muat();
        String nilai = PROPS.getProperty(kunci);
        return nilai == null || nilai.isBlank() ? bawaan : nilai.trim();
    }

    /** Baris pertama kop: instansi pemerintah. */
    public static String instansi() {
        return ambil("sekolah.instansi",
                "PEMERINTAH PROVINSI DAERAH KHUSUS IBUKOTA JAKARTA");
    }

    /** Baris kedua kop: dinas. */
    public static String dinas() {
        return ambil("sekolah.dinas", "DINAS PENDIDIKAN");
    }

    /** Nama sekolah pada kop (huruf kapital). */
    public static String nama() {
        return ambil("sekolah.nama", "SEKOLAH MENENGAH PERTAMA (SMP) NEGERI 147");
    }

    /** Nama sekolah bentuk pendek untuk kalimat (tanda tangan, judul). */
    public static String namaPendek() {
        return ambil("sekolah.nama.pendek", "SMP Negeri 147 Jakarta");
    }

    public static String alamat() {
        return ambil("sekolah.alamat",
                "Jl. Jambore No. 27, RT 004/RW 013, Cibubur, Kec. Ciracas, "
                        + "Jakarta Timur 13720");
    }

    public static String kontak() {
        return ambil("sekolah.kontak",
                "Telp. (021) 8719292  |  Email: smp14771@yahoo.com  |  "
                        + "Website: smpn147jkt.sch.id");
    }

    /** Nama Kepala Sekolah yang menandatangani laporan. */
    public static String kepalaSekolah() {
        return ambil("sekolah.kepala", "Damiri, M.Pd.");
    }

    /** NIP Kepala Sekolah (boleh kosong; akan dicetak sebagai titik-titik). */
    public static String nipKepalaSekolah() {
        return ambil("sekolah.nip", "");
    }

    /** Kota pada baris tanggal tanda tangan. */
    public static String kota() {
        return ambil("sekolah.kota", "Jakarta");
    }
}
