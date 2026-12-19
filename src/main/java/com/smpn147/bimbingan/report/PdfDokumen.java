package com.smpn147.bimbingan.report;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

/**
 * Penulis berkas PDF sederhana untuk laporan: satu halaman per permukaan,
 * memakai font standar Times-Roman/Times-Bold sehingga tidak perlu menanam font.
 */
final class PdfDokumen {

    private PdfDokumen() {
    }

    static void tulis(File berkas, List<PdfSurface> halaman, int lebar, int tinggi)
            throws IOException {
        int jumlahHalaman = halaman.size();
        int totalObjek = 4 + jumlahHalaman * 2;
        long[] offset = new long[totalObjek + 1];

        ByteArrayOutputStream keluaran = new ByteArrayOutputStream();
        tulisAscii(keluaran, "%PDF-1.4\n");
        keluaran.write(new byte[]{(byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3});
        tulisAscii(keluaran, "\n");

        catat(keluaran, offset, 1, "<< /Type /Catalog /Pages 2 0 R >>");

        StringBuilder anak = new StringBuilder();
        for (int i = 0; i < jumlahHalaman; i++) {
            anak.append(5 + i * 2).append(" 0 R ");
        }
        catat(keluaran, offset, 2, "<< /Type /Pages /Kids [" + anak.toString().trim()
                + "] /Count " + jumlahHalaman + " >>");
        catat(keluaran, offset, 3, "<< /Type /Font /Subtype /Type1 /BaseFont /Times-Roman"
                + " /Encoding /WinAnsiEncoding >>");
        catat(keluaran, offset, 4, "<< /Type /Font /Subtype /Type1 /BaseFont /Times-Bold"
                + " /Encoding /WinAnsiEncoding >>");

        for (int i = 0; i < jumlahHalaman; i++) {
            int nomorHalaman = 5 + i * 2;
            int nomorIsi = nomorHalaman + 1;
            catat(keluaran, offset, nomorHalaman,
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + lebar + " " + tinggi
                            + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >>"
                            + " /Contents " + nomorIsi + " 0 R >>");

            byte[] isi = halaman.get(i).isi().getBytes(StandardCharsets.ISO_8859_1);
            offset[nomorIsi] = keluaran.size();
            tulisAscii(keluaran, nomorIsi + " 0 obj\n<< /Length " + isi.length
                    + " >>\nstream\n");
            keluaran.write(isi);
            tulisAscii(keluaran, "\nendstream\nendobj\n");
        }

        long xref = keluaran.size();
        tulisAscii(keluaran, "xref\n0 " + (totalObjek + 1) + "\n");
        tulisAscii(keluaran, "0000000000 65535 f \n");
        for (int i = 1; i <= totalObjek; i++) {
            tulisAscii(keluaran, String.format(Locale.ROOT, "%010d 00000 n \n", offset[i]));
        }
        tulisAscii(keluaran, "trailer\n<< /Size " + (totalObjek + 1)
                + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");

        Files.write(berkas.toPath(), keluaran.toByteArray());
    }

    private static void catat(ByteArrayOutputStream keluaran, long[] offset, int nomor,
            String isi) {
        offset[nomor] = keluaran.size();
        tulisAscii(keluaran, nomor + " 0 obj\n" + isi + "\nendobj\n");
    }

    private static void tulisAscii(ByteArrayOutputStream keluaran, String teks) {
        byte[] bytes = teks.getBytes(StandardCharsets.ISO_8859_1);
        keluaran.write(bytes, 0, bytes.length);
    }
}
