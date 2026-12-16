package com.smpn147.bimbingan.impor;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Membaca lembar pertama file Excel (.xlsx) atau file .csv menjadi tabel teks,
 * tanpa pustaka tambahan. Sel tanggal Excel diubah ke dd/MM/yyyy, angka bulat
 * ditulis tanpa ".0".
 */
public final class TabelFile {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final LocalDate EPOCH_EXCEL = LocalDate.of(1899, 12, 30);
    private static final long BATAS_UKURAN_XML = 60L * 1024 * 1024;

    private TabelFile() {
    }

    /** Baca file sesuai ekstensinya (.xlsx atau .csv). */
    public static List<List<String>> baca(Path file) throws IOException {
        String nama = file.getFileName().toString().toLowerCase();
        if (nama.endsWith(".csv") || nama.endsWith(".txt")) {
            return bacaCsv(file);
        }
        if (nama.endsWith(".xls")) {
            throw new IOException("Format .xls (Excel 97-2003) belum didukung. Buka file di Excel "
                    + "lalu Simpan Sebagai \"Excel Workbook (.xlsx)\".");
        }
        return bacaXlsx(file);
    }

    // ------------------------------------------------------------------ XLSX

    public static List<List<String>> bacaXlsx(Path file) throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            Document workbook = xml(zip, "xl/workbook.xml");
            if (workbook == null) {
                throw new IOException("File bukan Excel .xlsx yang valid.");
            }
            String lembar = lokasiLembarPertama(zip, workbook);
            Document sheet = xml(zip, lembar);
            if (sheet == null) {
                throw new IOException("Lembar pertama tidak ditemukan di file Excel.");
            }
            List<String> teksBersama = teksBersama(zip);
            Gaya gaya = new Gaya(xml(zip, "xl/styles.xml"));

            List<List<String>> hasil = new ArrayList<>();
            NodeList baris = sheet.getElementsByTagNameNS("*", "row");
            int nomorSebelumnya = 0;
            for (int i = 0; i < baris.getLength(); i++) {
                Element row = (Element) baris.item(i);
                int nomor = row.hasAttribute("r") ? Integer.parseInt(row.getAttribute("r"))
                        : nomorSebelumnya + 1;
                while (hasil.size() < nomor - 1) {
                    hasil.add(new ArrayList<>());            // baris kosong yang dilewati
                }
                nomorSebelumnya = nomor;
                List<String> isi = new ArrayList<>();
                int kolomSebelumnya = -1;
                for (Node n = row.getFirstChild(); n != null; n = n.getNextSibling()) {
                    if (!(n instanceof Element c) || !"c".equals(c.getLocalName())) {
                        continue;
                    }
                    int kolom = c.hasAttribute("r") ? indeksKolom(c.getAttribute("r"))
                            : kolomSebelumnya + 1;
                    kolomSebelumnya = kolom;
                    while (isi.size() < kolom) {
                        isi.add("");
                    }
                    isi.add(nilaiSel(c, teksBersama, gaya));
                }
                hasil.add(isi);
            }
            return hasil;
        } catch (java.util.zip.ZipException e) {
            throw new IOException("File bukan Excel .xlsx yang valid.", e);
        }
    }

    private static String lokasiLembarPertama(ZipFile zip, Document workbook) throws IOException {
        NodeList sheets = workbook.getElementsByTagNameNS("*", "sheet");
        if (sheets.getLength() == 0) {
            throw new IOException("File Excel tidak berisi lembar kerja.");
        }
        Element pertama = (Element) sheets.item(0);
        String rid = pertama.getAttributeNS(
                "http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id");
        Document rels = xml(zip, "xl/_rels/workbook.xml.rels");
        if (rels != null && !rid.isEmpty()) {
            NodeList list = rels.getElementsByTagNameNS("*", "Relationship");
            for (int i = 0; i < list.getLength(); i++) {
                Element r = (Element) list.item(i);
                if (rid.equals(r.getAttribute("Id"))) {
                    String target = r.getAttribute("Target");
                    return target.startsWith("/") ? target.substring(1) : "xl/" + target;
                }
            }
        }
        return "xl/worksheets/sheet1.xml";
    }

    private static List<String> teksBersama(ZipFile zip) throws IOException {
        List<String> list = new ArrayList<>();
        Document doc = xml(zip, "xl/sharedStrings.xml");
        if (doc == null) {
            return list;
        }
        NodeList si = doc.getElementsByTagNameNS("*", "si");
        for (int i = 0; i < si.getLength(); i++) {
            list.add(gabungTeks((Element) si.item(i)));
        }
        return list;
    }

    /** Gabungkan semua &lt;t&gt; (termasuk rich text), abaikan teks fonetik &lt;rPh&gt;. */
    private static String gabungTeks(Element induk) {
        StringBuilder sb = new StringBuilder();
        NodeList t = induk.getElementsByTagNameNS("*", "t");
        for (int j = 0; j < t.getLength(); j++) {
            Node node = t.item(j);
            Node atas = node.getParentNode();
            if (atas != null && "rPh".equals(atas.getLocalName())) {
                continue;
            }
            sb.append(node.getTextContent());
        }
        return sb.toString();
    }

    private static String nilaiSel(Element c, List<String> teksBersama, Gaya gaya) {
        String tipe = c.getAttribute("t");
        if ("inlineStr".equals(tipe)) {
            NodeList is = c.getElementsByTagNameNS("*", "is");
            return is.getLength() == 0 ? "" : gabungTeks((Element) is.item(0)).trim();
        }
        String v = anak(c, "v");
        if (v == null) {
            return "";
        }
        switch (tipe) {
            case "s":
                try {
                    int idx = Integer.parseInt(v.trim());
                    return idx >= 0 && idx < teksBersama.size() ? teksBersama.get(idx).trim() : "";
                } catch (NumberFormatException e) {
                    return "";
                }
            case "b":
                return "1".equals(v.trim()) ? "TRUE" : "FALSE";
            case "str":
            case "e":
                return v.trim();
            default:
                break;
        }
        // angka (atau tanggal)
        try {
            BigDecimal angka = new BigDecimal(v.trim());
            int s = c.hasAttribute("s") ? Integer.parseInt(c.getAttribute("s")) : 0;
            if (gaya.tanggal(s) && angka.signum() > 0) {
                return TANGGAL.format(EPOCH_EXCEL.plusDays(angka.longValue()));
            }
            String polos = angka.stripTrailingZeros().toPlainString();
            return polos.equals("-0") ? "0" : polos;
        } catch (NumberFormatException e) {
            return v.trim();
        }
    }

    private static String anak(Element e, String nama) {
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el && nama.equals(el.getLocalName())) {
                return el.getTextContent();
            }
        }
        return null;
    }

    /** "AB12" -> 27 (0-based). */
    static int indeksKolom(String ref) {
        int hasil = 0;
        for (char ch : ref.toCharArray()) {
            if (ch >= 'A' && ch <= 'Z') {
                hasil = hasil * 26 + (ch - 'A' + 1);
            } else if (ch >= 'a' && ch <= 'z') {
                hasil = hasil * 26 + (ch - 'a' + 1);
            } else {
                break;
            }
        }
        return Math.max(0, hasil - 1);
    }

    private static Document xml(ZipFile zip, String nama) throws IOException {
        ZipEntry entry = zip.getEntry(nama);
        if (entry == null) {
            return null;
        }
        if (entry.getSize() > BATAS_UKURAN_XML) {
            throw new IOException("File Excel terlalu besar.");
        }
        try (InputStream in = zip.getInputStream(entry)) {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setXIncludeAware(false);
            f.setExpandEntityReferences(false);
            DocumentBuilder b = f.newDocumentBuilder();
            return b.parse(in);
        } catch (Exception e) {
            throw new IOException("Isi file Excel tidak bisa dibaca (" + nama + ").", e);
        }
    }

    /** Format angka per gaya sel, untuk mengenali sel bertipe tanggal. */
    private static final class Gaya {

        private final List<Integer> formatPerGaya = new ArrayList<>();
        private final Map<Integer, String> formatKustom = new HashMap<>();

        Gaya(Document styles) {
            if (styles == null) {
                return;
            }
            NodeList fmts = styles.getElementsByTagNameNS("*", "numFmt");
            for (int i = 0; i < fmts.getLength(); i++) {
                Element f = (Element) fmts.item(i);
                try {
                    formatKustom.put(Integer.parseInt(f.getAttribute("numFmtId")),
                            f.getAttribute("formatCode"));
                } catch (NumberFormatException ignored) {
                    // abaikan format rusak
                }
            }
            NodeList xfsInduk = styles.getElementsByTagNameNS("*", "cellXfs");
            if (xfsInduk.getLength() == 0) {
                return;
            }
            for (Node n = xfsInduk.item(0).getFirstChild(); n != null; n = n.getNextSibling()) {
                if (n instanceof Element xf && "xf".equals(xf.getLocalName())) {
                    String id = xf.getAttribute("numFmtId");
                    formatPerGaya.add(id.isEmpty() ? 0 : Integer.parseInt(id));
                }
            }
        }

        boolean tanggal(int indeksGaya) {
            if (indeksGaya < 0 || indeksGaya >= formatPerGaya.size()) {
                return false;
            }
            int id = formatPerGaya.get(indeksGaya);
            if ((id >= 14 && id <= 22) || (id >= 27 && id <= 36) || (id >= 45 && id <= 47)
                    || (id >= 50 && id <= 58)) {
                return true;
            }
            String kode = formatKustom.get(id);
            if (kode == null) {
                return false;
            }
            String bersih = kode.replaceAll("\"[^\"]*\"", "").replaceAll("\\[[^\\]]*\\]", "")
                    .replaceAll("\\\\.", "").toLowerCase();
            return bersih.contains("y") || bersih.contains("d");
        }
    }

    // ------------------------------------------------------------------- CSV

    /** CSV dengan pemisah ; atau , (dideteksi dari baris pertama), mendukung tanda kutip. */
    public static List<List<String>> bacaCsv(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        String teks = new String(bytes, StandardCharsets.UTF_8);
        if (teks.startsWith("﻿")) {
            teks = teks.substring(1);
        }
        if (teks.contains("�")) {
            teks = new String(bytes, java.nio.charset.Charset.forName("windows-1252"));
        }
        int akhirBaris = teks.indexOf('\n');
        String pertama = akhirBaris < 0 ? teks : teks.substring(0, akhirBaris);
        char pemisah = hitung(pertama, ';') > hitung(pertama, ',') ? ';'
                : hitung(pertama, '\t') > hitung(pertama, ',') ? '\t' : ',';

        List<List<String>> hasil = new ArrayList<>();
        List<String> baris = new ArrayList<>();
        StringBuilder sel = new StringBuilder();
        boolean kutip = false;
        for (int i = 0; i < teks.length(); i++) {
            char ch = teks.charAt(i);
            if (kutip) {
                if (ch == '"') {
                    if (i + 1 < teks.length() && teks.charAt(i + 1) == '"') {
                        sel.append('"');
                        i++;
                    } else {
                        kutip = false;
                    }
                } else {
                    sel.append(ch);
                }
            } else if (ch == '"') {
                kutip = true;
            } else if (ch == pemisah) {
                baris.add(sel.toString().trim());
                sel.setLength(0);
            } else if (ch == '\n' || ch == '\r') {
                if (ch == '\r' && i + 1 < teks.length() && teks.charAt(i + 1) == '\n') {
                    i++;
                }
                baris.add(sel.toString().trim());
                sel.setLength(0);
                hasil.add(baris);
                baris = new ArrayList<>();
            } else {
                sel.append(ch);
            }
        }
        if (sel.length() > 0 || !baris.isEmpty()) {
            baris.add(sel.toString().trim());
            hasil.add(baris);
        }
        return hasil;
    }

    private static int hitung(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == c) {
                n++;
            }
        }
        return n;
    }
}
