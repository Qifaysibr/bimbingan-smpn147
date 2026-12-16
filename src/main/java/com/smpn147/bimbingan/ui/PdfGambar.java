package com.smpn147.bimbingan.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/**
 * Menyimpan {@link Printable} sebagai PDF A4 tanpa pustaka tambahan dan tanpa
 * printer: setiap halaman digambar ke gambar resolusi tinggi lalu disematkan
 * ke PDF. Cocok untuk kartu, label, dan lembar cetak sederhana.
 */
public final class PdfGambar {

    private static final double A4_LEBAR = 595.28;
    private static final double A4_TINGGI = 841.89;
    private static final double MARGIN = 36;      // 0,5 inci
    private static final int DPI = 200;

    private PdfGambar() {
    }

    /** Format halaman A4 tegak dengan margin 0,5 inci. */
    public static PageFormat a4() {
        Paper kertas = new Paper();
        kertas.setSize(A4_LEBAR, A4_TINGGI);
        kertas.setImageableArea(MARGIN, MARGIN, A4_LEBAR - 2 * MARGIN, A4_TINGGI - 2 * MARGIN);
        PageFormat pf = new PageFormat();
        pf.setOrientation(PageFormat.PORTRAIT);
        pf.setPaper(kertas);
        return pf;
    }

    /** Gambar semua halaman {@code isi} lalu tulis sebagai PDF ke {@code tujuan}. */
    public static void simpan(Printable isi, Path tujuan) throws IOException {
        PageFormat pf = a4();
        double skala = DPI / 72.0;
        int lebarPx = (int) Math.round(A4_LEBAR * skala);
        int tinggiPx = (int) Math.round(A4_TINGGI * skala);

        List<byte[]> halaman = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            BufferedImage img = new BufferedImage(lebarPx, tinggiPx, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, lebarPx, tinggiPx);
            g.scale(skala, skala);
            int hasil;
            try {
                hasil = isi.print(g, pf, i);
            } catch (PrinterException e) {
                throw new IOException("Gagal menggambar halaman " + (i + 1), e);
            } finally {
                g.dispose();
            }
            if (hasil != Printable.PAGE_EXISTS) {
                break;
            }
            halaman.add(jpeg(img));
        }
        if (halaman.isEmpty()) {
            throw new IOException("Tidak ada halaman untuk disimpan.");
        }
        try (OutputStream out = Files.newOutputStream(tujuan)) {
            out.write(tulisPdf(halaman, lebarPx, tinggiPx));
        }
    }

    private static byte[] jpeg(BufferedImage img) throws IOException {
        ImageWriter penulis = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = penulis.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(0.9f);
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(buf)) {
            penulis.setOutput(ios);
            penulis.write(null, new IIOImage(img, null, null), param);
        } finally {
            penulis.dispose();
        }
        return buf.toByteArray();
    }

    /** PDF minimal: katalog, daftar halaman, lalu per halaman (page, konten, gambar). */
    private static byte[] tulisPdf(List<byte[]> gambar, int lebarPx, int tinggiPx)
            throws IOException {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offset = new ArrayList<>();
        int jumlahObjek = 2 + gambar.size() * 3;
        String lebar = String.format(java.util.Locale.ROOT, "%.2f", A4_LEBAR);
        String tinggi = String.format(java.util.Locale.ROOT, "%.2f", A4_TINGGI);

        tulis(pdf, "%PDF-1.4\n%âãÏÓ\n");

        offset.add(pdf.size());
        tulis(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < gambar.size(); i++) {
            kids.append(3 + i * 3).append(" 0 R ");
        }
        offset.add(pdf.size());
        tulis(pdf, "2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + gambar.size()
                + " >>\nendobj\n");

        for (int i = 0; i < gambar.size(); i++) {
            int idHalaman = 3 + i * 3;
            int idKonten = idHalaman + 1;
            int idGambar = idHalaman + 2;

            offset.add(pdf.size());
            tulis(pdf, idHalaman + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                    + lebar + " " + tinggi + "] /Resources << /XObject << /Im0 " + idGambar
                    + " 0 R >> >> /Contents " + idKonten + " 0 R >>\nendobj\n");

            byte[] konten = ("q " + lebar + " 0 0 " + tinggi + " 0 0 cm /Im0 Do Q\n")
                    .getBytes(StandardCharsets.US_ASCII);
            offset.add(pdf.size());
            tulis(pdf, idKonten + " 0 obj\n<< /Length " + konten.length + " >>\nstream\n");
            pdf.write(konten);
            tulis(pdf, "endstream\nendobj\n");

            byte[] jpg = gambar.get(i);
            offset.add(pdf.size());
            tulis(pdf, idGambar + " 0 obj\n<< /Type /XObject /Subtype /Image /Width " + lebarPx
                    + " /Height " + tinggiPx + " /ColorSpace /DeviceRGB /BitsPerComponent 8"
                    + " /Filter /DCTDecode /Length " + jpg.length + " >>\nstream\n");
            pdf.write(jpg);
            tulis(pdf, "\nendstream\nendobj\n");
        }

        int awalXref = pdf.size();
        StringBuilder xref = new StringBuilder("xref\n0 " + (jumlahObjek + 1) + "\n");
        xref.append("0000000000 65535 f \n");
        for (int o : offset) {
            xref.append(String.format("%010d 00000 n \n", o));
        }
        xref.append("trailer\n<< /Size ").append(jumlahObjek + 1)
                .append(" /Root 1 0 R >>\nstartxref\n").append(awalXref).append("\n%%EOF\n");
        tulis(pdf, xref.toString());
        return pdf.toByteArray();
    }

    private static void tulis(ByteArrayOutputStream out, String teks) throws IOException {
        out.write(teks.getBytes(StandardCharsets.ISO_8859_1));
    }
}
