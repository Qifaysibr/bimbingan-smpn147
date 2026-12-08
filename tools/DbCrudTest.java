import com.smpn147.bimbingan.dao.BimbinganDao;
import com.smpn147.bimbingan.dao.CatatanPerilakuDao;
import com.smpn147.bimbingan.dao.GuruDao;
import com.smpn147.bimbingan.dao.KelasDao;
import com.smpn147.bimbingan.dao.ReferensiDao;
import com.smpn147.bimbingan.dao.SiswaDao;
import com.smpn147.bimbingan.dao.SosiometriDao;
import com.smpn147.bimbingan.model.Models.KelasAjaran;
import com.smpn147.bimbingan.model.Models.Siswa;
import com.smpn147.bimbingan.model.Models.StatusPerilaku;
import com.smpn147.bimbingan.model.Models.TahunAjaran;
import java.time.LocalDate;
import java.util.List;

/**
 * Uji tulis (insert/update/delete) seluruh lapisan DAO terhadap database Supabase.
 * Data uji selalu dihapus kembali sehingga isi demo tidak berubah.
 */
public class DbCrudTest {

    private static int lulus;
    private static int gagal;

    public static void main(String[] args) {
        try {
            ujiGuru();
            ujiKelas();
            ujiSiswa();
            ujiStatusPerilaku();
            ujiCatatanPerilaku();
            ujiBimbingan();
            ujiSosiometri();
        } catch (Exception e) {
            gagal++;
            System.out.println("GAGAL tak terduga: " + e);
            e.printStackTrace();
        }
        System.out.println("\nRingkasan: " + lulus + " lulus, " + gagal + " gagal");
        System.exit(gagal == 0 ? 0 : 1);
    }

    private static void cek(String nama, boolean kondisi) {
        if (kondisi) {
            lulus++;
            System.out.println("OK   " + nama);
        } else {
            gagal++;
            System.out.println("GAGAL " + nama);
        }
    }

    private static void ujiGuru() {
        long jumlahAwal = GuruDao.jumlah();
        long id = GuruDao.simpan("999999999999999999", "Guru Uji Otomatis", "L",
                "081200000000", "Penguji", "AKTIF");
        cek("guru insert", GuruDao.byId(id) != null);

        GuruDao.ubah(id, "999999999999999999", "Guru Uji Diubah", "P", "081200000001",
                "Penguji", "AKTIF");
        cek("guru update", GuruDao.byId(id).nama().contains("Diubah"));

        GuruDao.hapus(id);
        cek("guru delete", GuruDao.byId(id) == null && GuruDao.jumlah() == jumlahAwal);
    }

    private static void ujiKelas() {
        TahunAjaran tahun = ReferensiDao.tahunAjaranAktif();
        if (tahun == null) {
            cek("kelas (tahun ajaran tersedia)", false);
            return;
        }
        long id = KelasDao.simpan("UJI-1", "Kelas Uji", "VIII", null, tahun.id());
        cek("kelas insert", KelasDao.cari("UJI-1").size() == 1);

        KelasDao.ubah(id, "UJI-1", "Kelas Uji Ubah", "IX", null, tahun.id());
        cek("kelas update", KelasDao.cari("UJI-1").get(0).nama().equals("Kelas Uji Ubah"));

        KelasDao.hapus(id);
        cek("kelas delete", KelasDao.cari("UJI-1").isEmpty());
    }

    private static void ujiSiswa() {
        TahunAjaran tahun = ReferensiDao.tahunAjaranAktif();
        List<KelasAjaran> daftarKelas = ReferensiDao.kelasAjaran(tahun.id());
        KelasAjaran kelasA = daftarKelas.get(0);
        KelasAjaran kelasB = daftarKelas.size() > 1 ? daftarKelas.get(1) : daftarKelas.get(0);

        long id = SiswaDao.simpan("UJI-9001", "0099009901", "Siswa Uji Otomatis", "L",
                "Jakarta", LocalDate.of(2011, 1, 5), "Jl. Uji No. 1", "081299990001", "AKTIF",
                kelasA.id());
        Siswa siswa = SiswaDao.byId(id);
        cek("siswa insert + penempatan kelas", siswa != null
                && siswa.kelas().equals(kelasA.kodeKelas()));
        cek("siswa cari", !SiswaDao.cari("Uji Otomatis").isEmpty());

        SiswaDao.ubah(id, "UJI-9001", "0099009901", "Siswa Uji Diubah", "P", "Bogor",
                LocalDate.of(2011, 2, 6), "Jl. Uji No. 2", "081299990002", "AKTIF", kelasB.id());
        Siswa siswaBaru = SiswaDao.byId(id);
        cek("siswa update + pindah kelas", siswaBaru.nama().contains("Diubah")
                && siswaBaru.kelas().equals(kelasB.kodeKelas()));

        SiswaDao.hapus(id);
        cek("siswa delete", SiswaDao.byId(id) == null);
    }

    private static void ujiStatusPerilaku() {
        long id = ReferensiDao.simpanStatus("UJI-SP", "Status Uji", "POSITIF",
                "Dibuat oleh uji otomatis", true);
        cek("status perilaku insert", ReferensiDao.statusPerilaku(true).stream()
                .anyMatch(s -> s.kode().equals("UJI-SP")));

        ReferensiDao.ubahStatus(id, "UJI-SP", "Status Uji Ubah", "PEMANTAUAN", "Diubah", false);
        StatusPerilaku status = ReferensiDao.statusPerilaku(true).stream()
                .filter(s -> s.kode().equals("UJI-SP")).findFirst().orElse(null);
        cek("status perilaku update", status != null && !status.aktif()
                && status.kategori().equals("PEMANTAUAN"));

        ReferensiDao.hapusStatus(id);
        cek("status perilaku delete", ReferensiDao.statusPerilaku(true).stream()
                .noneMatch(s -> s.kode().equals("UJI-SP")));
    }

    private static void ujiCatatanPerilaku() {
        Siswa siswa = SiswaDao.cari("").get(0);
        StatusPerilaku status = ReferensiDao.statusPerilaku().get(0);
        long idGuru = GuruDao.semua().get(0).id();

        long id = CatatanPerilakuDao.simpan(siswa.id(), idGuru, status.id(), LocalDate.now(),
                "Uji otomatis", "Catatan dibuat oleh uji otomatis", "Tidak ada");
        long jumlahSiswa = CatatanPerilakuDao.perSiswa(siswa.id()).size();
        cek("catatan insert", jumlahSiswa > 0);

        CatatanPerilakuDao.ubah(id, siswa.id(), idGuru, status.id(), LocalDate.now(),
                "Uji diubah", "Catatan diubah oleh uji otomatis", "Pemantauan");
        cek("catatan update", CatatanPerilakuDao.perSiswa(siswa.id()).stream()
                .anyMatch(c -> c.jenis().equals("Uji diubah")));

        CatatanPerilakuDao.hapus(id);
        cek("catatan delete", CatatanPerilakuDao.perSiswa(siswa.id()).size() == jumlahSiswa - 1);
    }

    private static void ujiBimbingan() {
        Siswa siswa = SiswaDao.cari("").get(0);
        long idGuru = GuruDao.semua().get(0).id();
        long idJenis = ReferensiDao.jenisBimbingan().get(0).id();
        String nomor = "BIM-UJI-" + System.currentTimeMillis();

        long id = BimbinganDao.simpan(nomor, siswa.id(), idGuru, idJenis, LocalDate.now(),
                "Uji otomatis", "Catatan uji", "Hasil uji", "Tidak ada");
        cek("bimbingan insert", BimbinganDao.perSiswa(siswa.id()).stream()
                .anyMatch(b -> b.no().equals(nomor)));

        BimbinganDao.ubah(id, nomor, siswa.id(), idGuru, idJenis, LocalDate.now(),
                "Tujuan diubah", "Catatan diubah", "Hasil diubah", "Lanjut");
        cek("bimbingan update", BimbinganDao.perSiswa(siswa.id()).stream()
                .anyMatch(b -> b.tujuan().equals("Tujuan diubah")));

        BimbinganDao.hapus(id);
        cek("bimbingan delete", BimbinganDao.perSiswa(siswa.id()).stream()
                .noneMatch(b -> b.no().equals(nomor)));
    }

    private static void ujiSosiometri() {
        TahunAjaran tahun = ReferensiDao.tahunAjaranAktif();
        KelasAjaran kelas = ReferensiDao.kelasAjaran(tahun.id()).get(0);
        long idGuru = GuruDao.semua().get(0).id();
        String nama = "Kegiatan Uji " + System.currentTimeMillis();

        long id = SosiometriDao.simpan(nama, kelas.id(), idGuru, LocalDate.now(), "DRAFT",
                "Teman belajar", "Siapa teman belajar kamu?", 3);
        cek("sosiometri insert", SosiometriDao.semua().stream()
                .anyMatch(k -> k.nama().equals(nama)));

        SosiometriDao.ubahStatus(id, "SELESAI");
        cek("sosiometri ubah status", SosiometriDao.semua().stream()
                .anyMatch(k -> k.nama().equals(nama) && k.status().equals("SELESAI")));

        SosiometriDao.hapus(id);
        cek("sosiometri delete", SosiometriDao.semua().stream()
                .noneMatch(k -> k.nama().equals(nama)));
    }
}
