package com.smpn147.bimbingan.impor;

import com.smpn147.bimbingan.db.Db;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Impor data siswa massal dari Excel/CSV: baca, periksa tiap baris terhadap
 * isi database, lalu simpan semua baris yang valid dalam satu transaksi.
 * Siswa dengan NIS yang sudah ada diperbarui (sel kosong tidak menimpa data
 * lama). Kelas yang belum ada dibuat otomatis di tahun ajaran aktif.
 */
public final class ImporSiswa {

    /** Kolom yang dikenali, beserta kata kunci judulnya (sudah dinormalisasi). */
    public enum Kolom {
        NIS("NIS", true, "nis", "nipd", "nomorinduksiswa", "noinduk", "nomorinduk"),
        NISN("NISN", false, "nisn"),
        NAMA("Nama Siswa", true, "namasiswa", "nama", "namalengkap"),
        JK("L/P", true, "lp", "jk", "jeniskelamin", "kelamin", "gender"),
        TEMPAT("Tempat Lahir", false, "tempatlahir", "tmplahir", "tmptlahir"),
        TANGGAL("Tanggal Lahir", false, "tanggallahir", "tgllahir", "tgllhr", "tanggallhr"),
        ALAMAT("Alamat", false, "alamat"),
        TELEPON("No. Telepon Wali", false, "notelponwali", "noteleponwali", "teleponwali",
                "telponwali", "nohpwali", "hpwali", "notelepon", "notelp", "nohp", "telepon", "hp"),
        KELAS("Kelas", false, "kelas", "rombel", "kodekelas");

        public final String judul;
        public final boolean wajib;
        final String[] kunci;

        Kolom(String judul, boolean wajib, String... kunci) {
            this.judul = judul;
            this.wajib = wajib;
            this.kunci = kunci;
        }
    }

    public enum Status { BARU, PERBARUI, GALAT }

    /** Satu baris data dari file setelah diperiksa. */
    public static final class Baris {
        public final int nomorBaris;            // nomor baris di Excel (1-based)
        public String nis;
        public String nisn;
        public String nama;
        public String jk;
        public String tempat;
        public LocalDate tanggal;
        public String alamat;
        public String telepon;
        public String kelas;                    // kode kelas (huruf besar)
        public String tingkat;                  // VII / VIII / IX
        public Status status = Status.BARU;
        public final List<String> catatan = new ArrayList<>();
        long idSiswa;

        Baris(int nomorBaris) {
            this.nomorBaris = nomorBaris;
        }

        void galat(String pesan) {
            status = Status.GALAT;
            catatan.add(pesan);
        }

        public String keterangan() {
            String dasar = switch (status) {
                case BARU -> "Baru";
                case PERBARUI -> "Perbarui (NIS sudah ada)";
                case GALAT -> "Galat";
            };
            return catatan.isEmpty() ? dasar : dasar + ": " + String.join("; ", catatan);
        }
    }

    /** Hasil pemeriksaan file. */
    public static final class Pratinjau {
        public final List<Baris> baris = new ArrayList<>();
        public final Map<Kolom, Integer> kolom = new LinkedHashMap<>();
        public final List<String> kelasBaru = new ArrayList<>();
        public Long idTahunAjaran;
        public String tahunAjaran;

        public long jumlah(Status s) {
            return baris.stream().filter(b -> b.status == s).count();
        }
    }

    /** Ringkasan setelah impor. */
    public record Hasil(int baru, int diperbarui, int kelasDibuat, int penempatan) {
    }

    private static final DateTimeFormatter[] FORMAT_TANGGAL = {
        DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("d.M.uuuu").withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("uuuu/M/d").withResolverStyle(ResolverStyle.STRICT),
    };
    private static final String[] BULAN = {"jan", "feb", "mar", "apr", "mei", "jun", "jul", "agu",
        "sep", "okt", "nov", "des"};
    private static final Pattern KELAS = Pattern.compile(
            "^(IX|VIII|VII|7|8|9)\\s*[-./ ]?\\s*([A-Z0-9]{0,4})$");

    private ImporSiswa() {
    }

    // -------------------------------------------------------------- periksa

    public static Pratinjau periksa(Path file) throws IOException {
        return periksa(TabelFile.baca(file));
    }

    public static Pratinjau periksa(List<List<String>> tabel) {
        Pratinjau p = new Pratinjau();
        int barisJudul = cariJudul(tabel, p.kolom);
        if (barisJudul < 0) {
            throw new IllegalArgumentException("Judul kolom tidak ditemukan. Baris judul harus "
                    + "memuat minimal kolom NIS dan Nama Siswa (pakai template dari aplikasi).");
        }
        for (Kolom k : Kolom.values()) {
            if (k.wajib && !p.kolom.containsKey(k)) {
                throw new IllegalArgumentException("Kolom wajib \"" + k.judul
                        + "\" tidak ditemukan di baris judul.");
            }
        }

        for (int r = barisJudul + 1; r < tabel.size(); r++) {
            List<String> isi = tabel.get(r);
            if (isi.stream().allMatch(s -> s == null || s.isBlank())) {
                continue;
            }
            Baris b = new Baris(r + 1);
            b.nis = bersih(ambil(isi, p.kolom.get(Kolom.NIS)));
            b.nisn = bersih(ambil(isi, p.kolom.get(Kolom.NISN)));
            b.nama = rapikanNama(ambil(isi, p.kolom.get(Kolom.NAMA)));
            b.jk = jenisKelamin(ambil(isi, p.kolom.get(Kolom.JK)));
            b.tempat = kosongNull(ambil(isi, p.kolom.get(Kolom.TEMPAT)));
            b.alamat = kosongNull(ambil(isi, p.kolom.get(Kolom.ALAMAT)));
            b.telepon = bersih(ambil(isi, p.kolom.get(Kolom.TELEPON)));
            String kelas = kosongNull(ambil(isi, p.kolom.get(Kolom.KELAS)));
            String tanggal = kosongNull(ambil(isi, p.kolom.get(Kolom.TANGGAL)));

            if (b.nis == null) {
                b.galat("NIS kosong");
            } else if (b.nis.length() > 20) {
                b.galat("NIS lebih dari 20 karakter");
            }
            if (b.nisn != null && b.nisn.length() > 20) {
                b.galat("NISN lebih dari 20 karakter");
            }
            if (b.nama == null) {
                b.galat("Nama kosong");
            } else if (b.nama.length() > 100) {
                b.galat("Nama lebih dari 100 karakter");
            }
            if (b.jk == null) {
                b.galat("L/P harus L atau P");
            }
            if (b.tempat != null && b.tempat.length() > 50) {
                b.galat("Tempat lahir lebih dari 50 karakter");
            }
            if (b.telepon != null && b.telepon.length() > 20) {
                b.galat("No. telepon lebih dari 20 karakter");
            }
            if (tanggal != null) {
                b.tanggal = tanggal(tanggal);
                if (b.tanggal == null) {
                    b.galat("Tanggal lahir \"" + tanggal + "\" tidak dikenali (pakai dd/mm/yyyy)");
                } else if (b.tanggal.isAfter(LocalDate.now()) || b.tanggal.getYear() < 1950) {
                    b.galat("Tanggal lahir tidak masuk akal");
                }
            }
            if (kelas != null) {
                Matcher m = KELAS.matcher(kelas.toUpperCase(Locale.ROOT).trim()
                        .replaceFirst("^(KELAS|ROMBEL)\\s*", ""));
                if (!m.matches()) {
                    b.galat("Kelas \"" + kelas + "\" tidak dikenali (contoh: VII-A, 8B, IX C)");
                } else {
                    b.tingkat = switch (m.group(1)) {
                        case "7", "VII" -> "VII";
                        case "8", "VIII" -> "VIII";
                        default -> "IX";
                    };
                    b.kelas = m.group(2).isEmpty() ? b.tingkat : b.tingkat + "-" + m.group(2);
                }
            }
            p.baris.add(b);
        }

        // Duplikat di dalam file
        Map<String, Integer> nisFile = new HashMap<>();
        Map<String, Integer> nisnFile = new HashMap<>();
        for (Baris b : p.baris) {
            if (b.nis != null) {
                Integer lain = nisFile.putIfAbsent(b.nis, b.nomorBaris);
                if (lain != null) {
                    b.galat("NIS sama dengan baris " + lain);
                }
            }
            if (b.nisn != null) {
                Integer lain = nisnFile.putIfAbsent(b.nisn, b.nomorBaris);
                if (lain != null) {
                    b.galat("NISN sama dengan baris " + lain);
                }
            }
        }
        return p;
    }

    /** Lengkapi pratinjau dengan data database: siswa yang sudah ada, NISN bentrok, kelas baru. */
    public static void cocokkanDatabase(Pratinjau p) {
        Map<String, Long> nisAda = new HashMap<>();
        Map<String, String> nisnAda = new HashMap<>();     // nisn -> nis pemilik
        for (Object[] r : Db.rows("select id_siswa, nis, nisn from public.tb_siswa")) {
            nisAda.put(String.valueOf(r[1]), ((Number) r[0]).longValue());
            if (r[2] != null) {
                nisnAda.put(String.valueOf(r[2]), String.valueOf(r[1]));
            }
        }
        Object[] ta = Db.rows("""
                select id_tahun_ajaran,
                       tahun_mulai || '/' || tahun_selesai || ' ' || initcap(semester::text)
                  from public.tb_tahun_ajaran where status_aktif limit 1
                """).stream().findFirst().orElse(null);
        p.idTahunAjaran = ta == null ? null : ((Number) ta[0]).longValue();
        p.tahunAjaran = ta == null ? null : String.valueOf(ta[1]);

        Set<String> kelasAda = new HashSet<>();
        for (Object[] r : Db.rows("select upper(kode_kelas) from public.tb_kelas")) {
            kelasAda.add(String.valueOf(r[0]));
        }

        p.kelasBaru.clear();
        for (Baris b : p.baris) {
            if (b.nis != null && nisAda.containsKey(b.nis)) {
                b.idSiswa = nisAda.get(b.nis);
                if (b.status != Status.GALAT) {
                    b.status = Status.PERBARUI;
                }
            }
            if (b.nisn != null && nisnAda.containsKey(b.nisn) && !nisnAda.get(b.nisn).equals(b.nis)) {
                b.galat("NISN sudah dipakai siswa lain (NIS " + nisnAda.get(b.nisn) + ")");
            }
            if (b.kelas != null && p.idTahunAjaran == null) {
                b.galat("Belum ada tahun ajaran aktif untuk penempatan kelas");
            }
            if (b.kelas != null && b.status != Status.GALAT && !kelasAda.contains(b.kelas)
                    && !p.kelasBaru.contains(b.kelas)) {
                p.kelasBaru.add(b.kelas);
            }
        }
    }

    // ---------------------------------------------------------------- simpan

    /** Simpan semua baris yang tidak galat dalam satu transaksi. */
    public static Hasil simpan(Pratinjau p) {
        return Db.withTransactionGet(con -> {
            int baru = 0;
            int ubah = 0;
            int penempatan = 0;
            Map<String, Long> kelasAjaran = new HashMap<>();
            int kelasDibuat = 0;

            for (Baris b : p.baris) {
                if (b.status == Status.GALAT) {
                    continue;
                }
                long id;
                if (b.status == Status.PERBARUI) {
                    perbarui(con, b);
                    id = b.idSiswa;
                    ubah++;
                } else {
                    id = sisip(con, b);
                    baru++;
                }
                if (b.kelas != null && p.idTahunAjaran != null) {
                    Long ka = kelasAjaran.get(b.kelas);
                    if (ka == null) {
                        long[] hasil = pastikanKelas(con, b.kelas, b.tingkat, p.idTahunAjaran);
                        ka = hasil[0];
                        kelasDibuat += (int) hasil[1];
                        kelasAjaran.put(b.kelas, ka);
                    }
                    if (tempatkan(con, id, ka)) {
                        penempatan++;
                    }
                }
            }
            return new Hasil(baru, ubah, kelasDibuat, penempatan);
        });
    }

    private static long sisip(Connection con, Baris b) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                insert into public.tb_siswa (nis, nisn, nama_siswa, jenis_kelamin, tempat_lahir,
                                             tanggal_lahir, alamat, no_telepon_wali)
                values (?, ?, ?, ?::public.jenis_kelamin, ?, ?, ?, ?)
                returning id_siswa
                """)) {
            ps.setString(1, b.nis);
            ps.setString(2, b.nisn);
            ps.setString(3, b.nama);
            ps.setString(4, b.jk);
            ps.setString(5, b.tempat);
            ps.setDate(6, b.tanggal == null ? null : Date.valueOf(b.tanggal));
            ps.setString(7, b.alamat);
            ps.setString(8, b.telepon);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    /** Perbarui siswa; sel kosong di file tidak menghapus data yang sudah ada. */
    private static void perbarui(Connection con, Baris b) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                update public.tb_siswa
                   set nisn = coalesce(?, nisn),
                       nama_siswa = ?,
                       jenis_kelamin = ?::public.jenis_kelamin,
                       tempat_lahir = coalesce(?, tempat_lahir),
                       tanggal_lahir = coalesce(?, tanggal_lahir),
                       alamat = coalesce(?, alamat),
                       no_telepon_wali = coalesce(?, no_telepon_wali)
                 where id_siswa = ?
                """)) {
            ps.setString(1, b.nisn);
            ps.setString(2, b.nama);
            ps.setString(3, b.jk);
            ps.setString(4, b.tempat);
            ps.setDate(5, b.tanggal == null ? null : Date.valueOf(b.tanggal));
            ps.setString(6, b.alamat);
            ps.setString(7, b.telepon);
            ps.setLong(8, b.idSiswa);
            ps.executeUpdate();
        }
    }

    /** Id kelas-ajaran untuk kode kelas di tahun ajaran; buat bila belum ada. {id, dibuat?1:0} */
    private static long[] pastikanKelas(Connection con, String kode, String tingkat, long idTa)
            throws SQLException {
        long idKelas = 0;
        long dibuat = 0;
        try (PreparedStatement ps = con.prepareStatement(
                "select id_kelas from public.tb_kelas where upper(kode_kelas) = ?")) {
            ps.setString(1, kode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    idKelas = rs.getLong(1);
                }
            }
        }
        if (idKelas == 0) {
            try (PreparedStatement ps = con.prepareStatement("""
                    insert into public.tb_kelas (kode_kelas, nama_kelas, tingkat)
                    values (?, ?, ?::public.tingkat_kelas) returning id_kelas
                    """)) {
                ps.setString(1, kode);
                ps.setString(2, "Kelas " + kode);
                ps.setString(3, tingkat);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    idKelas = rs.getLong(1);
                }
            }
            dibuat = 1;
        }
        try (PreparedStatement ps = con.prepareStatement("""
                insert into public.tb_kelas_ajaran (id_kelas, id_tahun_ajaran)
                values (?, ?)
                on conflict (id_kelas, id_tahun_ajaran) do update set id_kelas = excluded.id_kelas
                returning id_kelas_ajaran
                """)) {
            ps.setLong(1, idKelas);
            ps.setLong(2, idTa);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new long[]{rs.getLong(1), dibuat};
            }
        }
    }

    /** Jadikan kelas-ajaran ini penempatan aktif siswa. true bila ada perubahan. */
    private static boolean tempatkan(Connection con, long idSiswa, long idKa) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("""
                select 1 from public.tb_siswa_kelas
                 where id_siswa = ? and id_kelas_ajaran = ? and status = 'AKTIF'
                """)) {
            ps.setLong(1, idSiswa);
            ps.setLong(2, idKa);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return false;           // sudah di kelas itu
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement("""
                update public.tb_siswa_kelas set status = 'PINDAH'
                 where id_siswa = ? and status = 'AKTIF'
                """)) {
            ps.setLong(1, idSiswa);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement("""
                insert into public.tb_siswa_kelas (id_siswa, id_kelas_ajaran, tanggal_masuk, status)
                values (?, ?, current_date, 'AKTIF')
                on conflict (id_siswa, id_kelas_ajaran)
                do update set status = 'AKTIF', tanggal_masuk = current_date
                """)) {
            ps.setLong(1, idSiswa);
            ps.setLong(2, idKa);
            ps.executeUpdate();
        }
        return true;
    }

    // ------------------------------------------------------------ template

    /** Tulis template Excel kosong (lembar Data Siswa) + lembar Petunjuk berisi contoh. */
    public static void tulisTemplate(Path tujuan) throws IOException {
        List<String> judul = new ArrayList<>();
        for (Kolom k : Kolom.values()) {
            judul.add(k.wajib ? k.judul + " *" : k.judul);
        }
        int[] lebar = {14, 14, 30, 6, 16, 16, 34, 18, 10};
        String[] pilihan = new String[judul.size()];
        pilihan[Kolom.JK.ordinal()] = "L,P";

        List<List<String>> contoh = List.of(
                List.of("2210045", "0098765432", "Aulia Putri Ramadhani", "P", "Jakarta",
                        "12/05/2012", "Jl. Melati No. 5, Jakarta Timur", "081234567890", "VII-A"),
                List.of("2210051", "", "Bima Saputra", "L", "Bekasi", "03/11/2011", "",
                        "082112223333", "VIII-B"));
        List<List<String>> petunjuk = new ArrayList<>();
        petunjuk.add(List.of("PETUNJUK", ""));
        petunjuk.add(List.of("1", "Isi data siswa di lembar \"Data Siswa\" mulai baris 2. "
                + "Jangan mengubah baris judul."));
        petunjuk.add(List.of("2", "Kolom bertanda * wajib diisi: NIS, Nama Siswa, L/P."));
        petunjuk.add(List.of("3", "L/P: isi L (laki-laki) atau P (perempuan)."));
        petunjuk.add(List.of("4", "Tanggal Lahir: format dd/mm/yyyy, contoh 12/05/2012."));
        petunjuk.add(List.of("5", "Kelas: contoh VII-A, VIII-B, IX-C (atau 7A, 8B, 9C). "
                + "Kelas yang belum ada dibuat otomatis di tahun ajaran aktif."));
        petunjuk.add(List.of("6", "Siswa dengan NIS yang sudah ada akan DIPERBARUI. Sel kosong "
                + "tidak menghapus data lama."));
        petunjuk.add(List.of("7", "Kolom NIS, NISN, dan No. Telepon sudah berformat Teks agar "
                + "angka 0 di depan tidak hilang."));
        petunjuk.add(List.of("8", "Boleh juga menyalin dari file Dapodik/Excel lain: judul kolom "
                + "dikenali otomatis (NIS, NISN, Nama, JK, Tempat Lahir, Tanggal Lahir, Alamat, "
                + "No HP, Kelas/Rombel)."));
        petunjuk.add(List.of("", ""));
        petunjuk.add(List.of("CONTOH", "(baris di bawah hanya contoh, jangan disalin bila bukan "
                + "data asli)"));

        XlsxTulis.tulis(tujuan, List.of(
                new XlsxTulis.Lembar("Data Siswa", judul, List.of(), lebar, pilihan, 2000),
                new XlsxTulis.Lembar("Petunjuk", List.of("No", "Keterangan"), petunjuk,
                        new int[]{10, 110}, null, 0),
                new XlsxTulis.Lembar("Contoh", judul, contoh, lebar, null, 0)));
    }

    // -------------------------------------------------------------- bantuan

    private static int cariJudul(List<List<String>> tabel, Map<Kolom, Integer> peta) {
        for (int r = 0; r < Math.min(tabel.size(), 15); r++) {
            Map<Kolom, Integer> calon = new LinkedHashMap<>();
            List<String> isi = tabel.get(r);
            for (int c = 0; c < isi.size(); c++) {
                String n = normal(isi.get(c));
                if (n.isEmpty()) {
                    continue;
                }
                Kolom cocok = cocokkan(n);
                if (cocok != null && !calon.containsKey(cocok)) {
                    calon.put(cocok, c);
                }
            }
            if (calon.containsKey(Kolom.NIS) && calon.containsKey(Kolom.NAMA)) {
                peta.putAll(calon);
                return r;
            }
        }
        return -1;
    }

    private static Kolom cocokkan(String n) {
        // Cocok persis lebih dulu (agar "nisn" tidak tertangkap sebagai "nis").
        for (Kolom k : Kolom.values()) {
            for (String kunci : k.kunci) {
                if (n.equals(kunci)) {
                    return k;
                }
            }
        }
        for (Kolom k : Kolom.values()) {
            for (String kunci : k.kunci) {
                if (kunci.length() >= 4 && n.startsWith(kunci)) {
                    return k;
                }
            }
        }
        return null;
    }

    static String normal(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static String ambil(List<String> isi, Integer kolom) {
        if (kolom == null || kolom >= isi.size()) {
            return null;
        }
        return isi.get(kolom);
    }

    private static String kosongNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.replace(' ', ' ').trim().replaceAll("\\s+", " ");
        return t.isEmpty() || t.equals("-") ? null : t;
    }

    /** Untuk NIS/NISN/telepon: buang spasi, tanda kutip awal ('), dan ".0" dari angka. */
    private static String bersih(String s) {
        String t = kosongNull(s);
        if (t == null) {
            return null;
        }
        t = t.replaceFirst("^'", "").replace(" ", "");
        if (t.matches("\\d+\\.0+")) {
            t = t.substring(0, t.indexOf('.'));
        }
        if (t.matches("\\d+(\\.\\d+)?[eE]\\+?\\d+")) {
            t = new java.math.BigDecimal(t).toPlainString();
        }
        return t.isEmpty() ? null : t;
    }

    private static String rapikanNama(String s) {
        String t = kosongNull(s);
        if (t == null) {
            return null;
        }
        // NAMA HURUF BESAR SEMUA -> Nama Huruf Besar Semua
        if (t.equals(t.toUpperCase(Locale.ROOT)) && t.chars().anyMatch(Character::isLetter)) {
            StringBuilder sb = new StringBuilder();
            for (String kata : t.toLowerCase(Locale.ROOT).split(" ")) {
                if (!kata.isEmpty()) {
                    sb.append(Character.toUpperCase(kata.charAt(0))).append(kata.substring(1)).append(' ');
                }
            }
            t = sb.toString().trim();
        }
        return t;
    }

    private static String jenisKelamin(String s) {
        String n = normal(s);
        if (n.isEmpty()) {
            return null;
        }
        if (n.equals("l") || n.startsWith("laki") || n.equals("lk") || n.equals("pria")
                || n.equals("male") || n.equals("m")) {
            return "L";
        }
        if (n.equals("p") || n.startsWith("perempuan") || n.equals("pr") || n.equals("wanita")
                || n.equals("female") || n.equals("f")) {
            return "P";
        }
        return null;
    }

    static LocalDate tanggal(String s) {
        String t = s.trim();
        if (t.matches("\\d{4,5}(\\.0+)?")) {                 // nomor seri Excel di sel teks
            long seri = Long.parseLong(t.replaceAll("\\..*", ""));
            if (seri > 10000 && seri < 80000) {
                return LocalDate.of(1899, 12, 30).plusDays(seri);
            }
        }
        for (DateTimeFormatter f : FORMAT_TANGGAL) {
            try {
                return LocalDate.parse(t, f);
            } catch (DateTimeParseException ignored) {
                // coba format berikutnya
            }
        }
        // "12 Mei 2012" / "12 Agustus 2012"
        Matcher m = Pattern.compile("^(\\d{1,2})\\s+([A-Za-z]+)\\s+(\\d{4})$").matcher(t);
        if (m.matches()) {
            String b = m.group(2).toLowerCase(Locale.ROOT);
            for (int i = 0; i < BULAN.length; i++) {
                if (b.startsWith(BULAN[i]) || (i == 7 && b.startsWith("aug"))
                        || (i == 4 && b.startsWith("may")) || (i == 9 && b.startsWith("oct"))
                        || (i == 11 && b.startsWith("dec"))) {
                    try {
                        return LocalDate.of(Integer.parseInt(m.group(3)), i + 1,
                                Integer.parseInt(m.group(1)));
                    } catch (java.time.DateTimeException e) {
                        return null;
                    }
                }
            }
        }
        return null;
    }
}
