package com.smpn147.bimbingan;

import com.smpn147.bimbingan.forms.LoginForm;
import com.smpn147.bimbingan.ui.Theme;
import java.awt.Font;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Titik masuk Aplikasi Bimbingan Siswa SMPN 147.
 *
 * <p>Aplikasi memakai Java Swing dan PostgreSQL (Neon). Konfigurasi koneksi
 * dibaca dari {@code .env.local} (hasil {@code neon deploy}) atau
 * {@code config/db.properties}.</p>
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Look and feel bawaan Java tetap dipakai bila sistem tidak mendukung.
            }
            // Ukuran teks & komponen mengikuti layar, supaya tidak kecil saat
            // jendela dimaksimalkan di monitor besar.
            Theme.setSkala(skalaLayar());
            UIManager.put("OptionPane.messageFont", Theme.font(11.5, Font.PLAIN));
            UIManager.put("OptionPane.buttonFont", Theme.font(11, Font.BOLD));
            UIManager.put("Label.font", Theme.font(11, Font.PLAIN));
            UIManager.put("Table.font", Theme.font(10.5, Font.PLAIN));
            UIManager.put("TableHeader.font", Theme.font(9.5, Font.BOLD));

            new LoginForm().setVisible(true);
        });
    }

    /**
     * Hitung skala UI. Urutan prioritas: system property {@code -Dbimbingan.uiScale},
     * environment {@code BIMBINGAN_UI_SCALE}, lalu ukuran layar yang dipakai.
     */
    private static double skalaLayar() {
        String atur = System.getProperty("bimbingan.uiScale");
        if (atur == null || atur.isBlank()) {
            atur = System.getenv("BIMBINGAN_UI_SCALE");
        }
        if (atur != null && !atur.isBlank()) {
            try {
                return Double.parseDouble(atur.trim().replace(',', '.'));
            } catch (NumberFormatException ignored) {
                // Nilai tidak valid: jatuh ke perhitungan ukuran layar.
            }
        }
        try {
            GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice alat = env.getDefaultScreenDevice();
            Rectangle batas = alat.getDefaultConfiguration().getBounds();
            return Theme.skalaUntukLayar(batas.width, batas.height);
        } catch (RuntimeException e) {
            return Theme.SKALA_MINIMUM;
        }
    }
}
