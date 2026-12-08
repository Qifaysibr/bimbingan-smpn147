import com.smpn147.bimbingan.auth.AuthService;
import com.smpn147.bimbingan.auth.Session;
import com.smpn147.bimbingan.forms.MainShell;
import com.smpn147.bimbingan.model.Models.Pengguna;
import com.smpn147.bimbingan.ui.NavButton;
import java.lang.reflect.Field;
import javax.swing.SwingUtilities;

/** Uji login tiap role dan hak akses menu pada jendela utama. */
public class RoleTest {

    private static int gagal;

    public static void main(String[] args) throws Exception {
        cekAkun("admin@bimbingan.test", "admin123", "ADMIN", true, true);
        cekAkun("rina@bimbingan.test", "bk12345", "GURU_BK", true, true);
        cekAkun("siti@bimbingan.test", "wali12345", "WALI_KELAS", false, false);
        System.out.println(gagal == 0 ? "Semua role lulus" : gagal + " pemeriksaan gagal");
        System.exit(gagal == 0 ? 0 : 1);
    }

    private static void cekAkun(String email, String sandi, String roleDiharapkan,
            boolean bolehGuru, boolean bolehBimbingan) throws Exception {
        Pengguna pengguna = AuthService.login(email, sandi);
        Session.mulai(pengguna);
        boolean roleCocok = pengguna.role().equals(roleDiharapkan);

        Object[] hasil = new Object[3];
        SwingUtilities.invokeAndWait(() -> {
            MainShell shell = new MainShell();
            shell.setVisible(false);
            try {
                Field f = MainShell.class.getDeclaredField("sidebar");
                f.setAccessible(true);
                Object sidebar = f.get(shell);
                java.lang.reflect.Method get = sidebar.getClass().getMethod("getButton", String.class);
                NavButton guru = (NavButton) get.invoke(sidebar, "guru");
                NavButton bimbingan = (NavButton) get.invoke(sidebar, "bimbingan");
                hasil[0] = guru != null && guru.isVisible();
                hasil[1] = bimbingan != null && bimbingan.isVisible();
            } catch (ReflectiveOperationException e) {
                hasil[0] = "galat: " + e;
            }
            shell.dispose();
        });

        boolean guruTerlihat = Boolean.TRUE.equals(hasil[0]);
        boolean bimbinganTerlihat = Boolean.TRUE.equals(hasil[1]);
        boolean lulus = roleCocok
                && guruTerlihat == bolehGuru
                && bimbinganTerlihat == bolehBimbingan;

        System.out.printf("%-26s role=%-11s menuGuru=%-5s menuBimbingan=%-5s %s%n",
                email, pengguna.role(), guruTerlihat, bimbinganTerlihat,
                lulus ? "OK" : "GAGAL");
        if (!lulus) {
            gagal++;
        }
        Session.akhiri();
    }
}
