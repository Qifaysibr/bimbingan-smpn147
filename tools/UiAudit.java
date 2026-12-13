import com.smpn147.bimbingan.auth.AuthService;
import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.forms.pages.BimbinganPage;
import com.smpn147.bimbingan.forms.pages.DashboardPage;
import com.smpn147.bimbingan.forms.pages.DiagramPage;
import com.smpn147.bimbingan.forms.pages.GuruPage;
import com.smpn147.bimbingan.forms.pages.KelasPage;
import com.smpn147.bimbingan.forms.pages.LaporanPage;
import com.smpn147.bimbingan.forms.pages.Page;
import com.smpn147.bimbingan.forms.pages.PencatatanPage;
import com.smpn147.bimbingan.forms.pages.SiswaPage;
import com.smpn147.bimbingan.forms.pages.SosiometriPage;
import com.smpn147.bimbingan.forms.pages.StatusPerilakuPage;
import com.smpn147.bimbingan.forms.pages.VoteSosiometriPage;
import com.smpn147.bimbingan.model.Models.Pengguna;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

/** Pemeriksaan tata letak: ukuran kartu, tabel, dan komponen berukuran nol. */
public class UiAudit {

    public static void main(String[] args) throws Exception {
        Pengguna pengguna = AuthService.login("rina@bimbingan.test", "bk12345");
        Session.mulai(pengguna);

        Page[] daftar = {
            new DashboardPage(), new SiswaPage(), new KelasPage(), new GuruPage(),
            new StatusPerilakuPage(), new PencatatanPage(), new BimbinganPage(),
            new SosiometriPage(), new DiagramPage(), new LaporanPage(),
            new VoteSosiometriPage()
        };

        for (Page halaman : daftar) {
            SwingUtilities.invokeAndWait(halaman::refresh);
            JComponent tampilan = (JComponent) halaman.view();
            tampilan.setSize(1134, 700);
            layoutRekursif(tampilan);

            List<String> masalah = new ArrayList<>();
            List<JTable> tabel = new ArrayList<>();
            kumpulkan(tampilan, tabel, masalah);

            StringBuilder tabelInfo = new StringBuilder();
            for (JTable t : tabel) {
                tabelInfo.append(t.getWidth()).append('x').append(t.getHeight()).append(' ');
                if (t.getWidth() < 200 || t.getHeight() < 60) {
                    masalah.add("tabel terlalu kecil " + t.getWidth() + "x" + t.getHeight());
                }
            }
            System.out.printf("%-22s tabel=[%s] %s%n", halaman.title(), tabelInfo.toString().trim(),
                    masalah.isEmpty() ? "OK" : "MASALAH: " + masalah);
        }
        System.exit(0);
    }

    private static void kumpulkan(Container wadah, List<JTable> tabel, List<String> masalah) {
        for (Component anak : wadah.getComponents()) {
            if (!anak.isVisible()) {
                continue;
            }
            if (anak instanceof JTable t) {
                tabel.add(t);
            }
            if (anak instanceof Container k) {
                if (k.getComponentCount() > 0 && (k.getWidth() == 0 || k.getHeight() == 0)) {
                    masalah.add(k.getClass().getSimpleName() + " ukuran nol");
                }
                kumpulkan(k, tabel, masalah);
            }
        }
    }

    private static void layoutRekursif(Container wadah) {
        wadah.doLayout();
        for (Component anak : wadah.getComponents()) {
            if (anak instanceof Container k) {
                layoutRekursif(k);
            }
        }
    }
}
