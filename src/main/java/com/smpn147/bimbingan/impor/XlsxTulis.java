package com.smpn147.bimbingan.impor;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Penulis .xlsx sederhana (tanpa pustaka tambahan) untuk template impor:
 * beberapa lembar berisi teks, baris judul tebal dan dibekukan, semua kolom
 * berformat Teks (agar NIS/NISN/no. HP tidak kehilangan angka 0 di depan),
 * serta pilihan daftar (data validation) opsional per kolom.
 */
public final class XlsxTulis {

    /** Satu lembar kerja. {@code pilihan[i]} = daftar nilai untuk kolom i, atau null. */
    public record Lembar(String nama, List<String> judul, List<List<String>> isi,
                         int[] lebarKolom, String[] pilihan, int barisPilihan) {
    }

    private XlsxTulis() {
    }

    public static void tulis(Path tujuan, List<Lembar> daftar) throws IOException {
        try (OutputStream out = Files.newOutputStream(tujuan);
             ZipOutputStream zip = new ZipOutputStream(out)) {
            StringBuilder ct = new StringBuilder("""
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                    <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                    """);
            for (int i = 1; i <= daftar.size(); i++) {
                ct.append("<Override PartName=\"/xl/worksheets/sheet").append(i)
                  .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>\n");
            }
            ct.append("</Types>");
            masuk(zip, "[Content_Types].xml", ct.toString());

            masuk(zip, "_rels/.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    </Relationships>""");

            StringBuilder wb = new StringBuilder("""
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                    <sheets>
                    """);
            StringBuilder rels = new StringBuilder("""
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    """);
            for (int i = 1; i <= daftar.size(); i++) {
                wb.append("<sheet name=\"").append(esc(daftar.get(i - 1).nama()))
                  .append("\" sheetId=\"").append(i).append("\" r:id=\"rId").append(i).append("\"/>\n");
                rels.append("<Relationship Id=\"rId").append(i)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                    .append(i).append(".xml\"/>\n");
            }
            int idGaya = daftar.size() + 1;
            rels.append("<Relationship Id=\"rId").append(idGaya)
                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>\n");
            wb.append("</sheets>\n</workbook>");
            rels.append("</Relationships>");
            masuk(zip, "xl/workbook.xml", wb.toString());
            masuk(zip, "xl/_rels/workbook.xml.rels", rels.toString());

            // Gaya: 0 = bawaan, 1 = teks (@), 2 = teks + tebal + latar abu-biru
            masuk(zip, "xl/styles.xml", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                    <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
                    <fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFDBEAFE"/><bgColor indexed="64"/></patternFill></fill></fills>
                    <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
                    <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                    <cellXfs count="3">
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                    <xf numFmtId="49" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
                    <xf numFmtId="49" fontId="1" fillId="2" borderId="0" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1"/>
                    </cellXfs>
                    <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
                    </styleSheet>""");

            for (int i = 1; i <= daftar.size(); i++) {
                masuk(zip, "xl/worksheets/sheet" + i + ".xml", lembar(daftar.get(i - 1)));
            }
        }
    }

    private static String lembar(Lembar l) {
        int kolom = l.judul().size();
        StringBuilder sb = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                <sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>
                <cols>
                """);
        for (int k = 0; k < kolom; k++) {
            int lebar = l.lebarKolom() != null && k < l.lebarKolom().length ? l.lebarKolom()[k] : 18;
            sb.append("<col min=\"").append(k + 1).append("\" max=\"").append(k + 1)
              .append("\" width=\"").append(lebar).append("\" style=\"1\" customWidth=\"1\"/>\n");
        }
        sb.append("</cols>\n<sheetData>\n");
        sb.append(baris(1, l.judul(), 2));
        int r = 2;
        if (l.isi() != null) {
            for (List<String> isi : l.isi()) {
                sb.append(baris(r++, isi, 1));
            }
        }
        sb.append("</sheetData>\n");
        if (l.pilihan() != null) {
            StringBuilder dv = new StringBuilder();
            int n = 0;
            for (int k = 0; k < l.pilihan().length; k++) {
                if (l.pilihan()[k] == null) {
                    continue;
                }
                String kol = namaKolom(k);
                dv.append("<dataValidation type=\"list\" allowBlank=\"1\" showErrorMessage=\"1\" sqref=\"")
                  .append(kol).append("2:").append(kol).append(l.barisPilihan())
                  .append("\"><formula1>\"").append(esc(l.pilihan()[k])).append("\"</formula1></dataValidation>");
                n++;
            }
            if (n > 0) {
                sb.append("<dataValidations count=\"").append(n).append("\">").append(dv)
                  .append("</dataValidations>\n");
            }
        }
        sb.append("</worksheet>");
        return sb.toString();
    }

    private static String baris(int r, List<String> isi, int gaya) {
        StringBuilder sb = new StringBuilder("<row r=\"").append(r).append("\">");
        for (int k = 0; k < isi.size(); k++) {
            String v = isi.get(k);
            sb.append("<c r=\"").append(namaKolom(k)).append(r).append("\" s=\"").append(gaya)
              .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
              .append(esc(v == null ? "" : v)).append("</t></is></c>");
        }
        return sb.append("</row>\n").toString();
    }

    static String namaKolom(int indeks) {
        StringBuilder sb = new StringBuilder();
        int n = indeks + 1;
        while (n > 0) {
            int sisa = (n - 1) % 26;
            sb.insert(0, (char) ('A' + sisa));
            n = (n - 1) / 26;
        }
        return sb.toString();
    }

    private static String esc(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                default -> {
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {
                        sb.append(ch);
                    }
                }
            }
        }
        return sb.toString();
    }

    private static void masuk(ZipOutputStream zip, String nama, String isi) throws IOException {
        zip.putNextEntry(new ZipEntry(nama));
        zip.write(isi.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
