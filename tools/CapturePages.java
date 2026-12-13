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
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/**
 * Alat bantu dokumentasi: render setiap halaman menjadi PNG tanpa membuka jendela.
 *
 * <p>Jalankan dari folder proyek setelah {@code ./build.sh}:</p>
 * <pre>
 * javac -d build/tools -cp "build/classes:lib/*" tools/CapturePages.java
 * java -cp "build/tools:build/classes:lib/*" CapturePages
 * </pre>
 */
public class CapturePages {

    private static final String FOLDER = "docs/tangkapan";

    public static void main(String[] args) throws Exception {
        Pengguna pengguna = AuthService.login(System.getProperty("email", "rina@bimbingan.test"),
                System.getProperty("sandi", "bk12345"));
        Session.mulai(pengguna);

        Page[] daftar = {
            new DashboardPage(), new SiswaPage(), new KelasPage(), new GuruPage(),
            new StatusPerilakuPage(), new PencatatanPage(), new BimbinganPage(),
            new SosiometriPage(), new DiagramPage(), new LaporanPage(),
            new VoteSosiometriPage()
        };

        new File(FOLDER).mkdirs();
        int nomor = 1;
        for (Page halaman : daftar) {
            final Exception[] galat = new Exception[1];
            SwingUtilities.invokeAndWait(() -> {
                try {
                    halaman.refresh();
                } catch (RuntimeException e) {
                    galat[0] = e;
                }
            });
            if (galat[0] != null) {
                System.out.println("GAGAL refresh " + halaman.title() + ": " + galat[0].getMessage());
            }
            simpan((JComponent) halaman.view(),
                    String.format("%02d-%s", nomor++, kunci(halaman.title())), 1134, 700);
        }
        System.out.println("Selesai. Berkas di " + FOLDER);
        System.exit(0);
    }

    private static String kunci(String judul) {
        return judul.toLowerCase().replace(' ', '-').replace("&", "dan");
    }

    private static void simpan(JComponent komponen, String nama, int lebar, int tinggi)
            throws Exception {
        komponen.setSize(lebar, tinggi);
        layoutRekursif(komponen);
        BufferedImage gambar = new BufferedImage(lebar, tinggi, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = gambar.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, lebar, tinggi);
        komponen.printAll(g);
        g.dispose();
        File berkas = new File(FOLDER, nama + ".png");
        ImageIO.write(gambar, "png", berkas);
        System.out.println("simpan " + berkas.getName());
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
