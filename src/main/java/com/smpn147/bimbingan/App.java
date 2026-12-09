package com.smpn147.bimbingan;

import com.smpn147.bimbingan.forms.LoginForm;
import com.smpn147.bimbingan.ui.Theme;
import java.awt.Font;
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
            UIManager.put("OptionPane.messageFont", Theme.font(11.5, Font.PLAIN));
            UIManager.put("OptionPane.buttonFont", Theme.font(11, Font.BOLD));
            UIManager.put("Label.font", Theme.font(11, Font.PLAIN));
            UIManager.put("Table.font", Theme.font(10.5, Font.PLAIN));
            UIManager.put("TableHeader.font", Theme.font(9.5, Font.BOLD));

            new LoginForm().setVisible(true);
        });
    }
}
