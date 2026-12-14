import com.smpn147.bimbingan.mobile.db.*;
import com.smpn147.bimbingan.mobile.model.Models.*;
import java.time.LocalDate;
import java.util.List;

public class UjiSemua {
    static int ok = 0, gagal = 0;
    interface Cek { Object ambil() throws Exception; }
    static void uji(String nama, Cek c) {
        try {
            Object hasil = c.ambil();
            String info = hasil instanceof List<?> l ? l.size() + " baris" : String.valueOf(hasil);
            System.out.printf("OK   %-28s %s%n", nama, info);
            ok++;
        } catch (Exception e) {
            System.out.printf("GAGAL %-27s %s%n", nama, e.getMessage());
            gagal++;
        }
    }
    public static void main(String[] a) throws Exception {
        Db.init();
        uji("login(admin)", () -> {
            Akun ak = Repositori.login("admin@bimbingan.test", "admin123");
            return ak == null ? "null" : ak.role() + "/guru=" + ak.idGuru();
        });
        uji("daftarSiswa", () -> Repositori.daftarSiswa(null));
        uji("daftarSiswa(cari)", () -> Repositori.daftarSiswa("a"));
        uji("siswaById", () -> Repositori.siswaById(1).nama());
        uji("daftarKelas", () -> Repositori.daftarKelas());
        uji("daftarTahunAjaran", () -> Repositori.daftarTahunAjaran());
        TahunAjaran ta = Repositori.tahunAjaranAktif();
        uji("tahunAjaranAktif", () -> ta == null ? "null" : ta.toString());
        uji("daftarKelasAjaran", () -> Repositori.daftarKelasAjaran(ta.id()));
        List<KelasAjaran> ka = Repositori.daftarKelasAjaran(ta.id());
        uji("siswaDiKelasAjaran", () -> Repositori.siswaDiKelasAjaran(ka.get(0).id()));
        uji("daftarGuru", () -> Repositori.daftarGuru());
        uji("daftarJenisBimbingan", () -> RepositoriBimbingan.daftarJenisBimbingan());
        uji("daftarBimbingan", () -> RepositoriBimbingan.daftarBimbingan(null, 0, 0));
        uji("daftarBimbingan(cari)", () -> RepositoriBimbingan.daftarBimbingan("konseling", 0, 0));
        List<Bimbingan> bim = RepositoriBimbingan.daftarBimbingan(null, 0, 0);
        uji("bimbinganById", () -> RepositoriBimbingan.bimbinganById(bim.get(0).id()));
        uji("daftarCatatan", () -> RepositoriBimbingan.daftarCatatan(0, 0));
        List<CatatanPerilaku> cat = RepositoriBimbingan.daftarCatatan(0, 0);
        uji("catatanById", () -> RepositoriBimbingan.catatanById(cat.get(0).id()));
        uji("daftarStatusPerilaku", () -> RepositoriBimbingan.daftarStatusPerilaku());
        uji("bimbinganRentang", () -> RepositoriBimbingan.daftarBimbinganRentang(
                LocalDate.now().minusDays(60), LocalDate.now()));
        uji("rekapPerilaku", () -> RepositoriBimbingan.rekapPerilaku(0));
        uji("rekapPerilaku(kelas)", () -> RepositoriBimbingan.rekapPerilaku(ka.get(0).id()));
        uji("statistik", () -> {
            Statistik s = RepositoriBimbingan.statistik();
            return "siswa=" + s.totalSiswa() + " guru=" + s.totalGuru() + " kelas=" + s.totalKelas()
                 + " bimBulanIni=" + s.bimbinganBulanIni() + " catBulanIni=" + s.catatanBulanIni()
                 + " perhatian=" + s.siswaPerluPerhatian();
        });

        // ---------- Sosiometri ----------
        uji("sosiometri:daftarKegiatan", () -> {
            List<com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.Kegiatan> daftar =
                    com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.daftarKegiatan();
            return daftar.size() + " kegiatan, pertama: "
                    + (daftar.isEmpty() ? "-" : daftar.get(0).nama());
        });
        var daftarKeg = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.daftarKegiatan();
        if (!daftarKeg.isEmpty()) {
            long idKeg = daftarKeg.get(0).id();
            uji("sosiometri:hasil(node)", () -> {
                var hasil = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.hasil(idKeg);
                return hasil.node().size() + " node, " + hasil.edge().size() + " edge";
            });
            uji("sosiometri:pertanyaan", () -> {
                var p = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.pertanyaan(idKeg);
                return p == null ? "null" : p.kriteria() + "/maks " + p.maksimal();
            });
            uji("sosiometri:peserta", () -> {
                var p = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.peserta(idKeg);
                return p.size() + " peserta, pertama: " + (p.isEmpty() ? "-" : p.get(0).nama());
            });
            uji("sosiometri:pilihanPemilih", () -> {
                var orang = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.peserta(idKeg);
                if (orang.isEmpty()) return "tidak ada peserta";
                var dipilih = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri
                        .pilihanPemilih(idKeg, orang.get(0).id());
                return orang.get(0).nama() + " memilih " + dipilih.size() + " teman";
            });
            uji("sosiometri:vote", () -> {
                var v = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.vote(idKeg);
                return v.size() + " baris, pertama: "
                        + (v.isEmpty() ? "-" : v.get(0).pemilih() + " -> " + v.get(0).dipilih());
            });
            uji("sosiometri:hasil(isi)", () -> {
                var hasil = com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.hasil(idKeg);
                long maks = hasil.node().stream().mapToLong(n -> n.diterima()).max().orElse(0);
                String bintang = hasil.node().stream()
                        .filter(n -> n.diterima() == maks).findFirst()
                        .map(n -> n.nama()).orElse("-");
                return "bintang=" + bintang + " (" + maks + ")";
            });
        }
        System.out.println("\nHASIL: " + ok + " OK, " + gagal + " GAGAL");
        if (gagal > 0) System.exit(1);
    }
}
