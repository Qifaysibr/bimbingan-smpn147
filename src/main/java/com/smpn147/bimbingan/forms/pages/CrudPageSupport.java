package com.smpn147.bimbingan.forms.pages;

import com.smpn147.bimbingan.ui.AppButton;
import com.smpn147.bimbingan.ui.FormKit;
import com.smpn147.bimbingan.ui.Icons;
import com.smpn147.bimbingan.ui.RoundedPanel;
import com.smpn147.bimbingan.ui.Theme;
import com.smpn147.bimbingan.ui.Ui;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Bagian tampilan yang dipakai bersama oleh halaman-halaman CRUD. */
final class CrudPageSupport {

    private CrudPageSupport() {
    }

    /** Tata letak standar: kartu formulir di kiri, kartu daftar data di kanan. */
    static JPanel halaman(JComponent kartuForm, JComponent kartuDaftar) {
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(true);
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        GridBagConstraints kiri = new GridBagConstraints();
        kiri.gridx = 0;
        kiri.gridy = 0;
        kiri.weightx = 0;
        kiri.weighty = 1;
        kiri.fill = GridBagConstraints.BOTH;
        kiri.insets = new Insets(0, 0, 0, 14);
        kiri.anchor = GridBagConstraints.NORTHWEST;
        root.add(kartuForm, kiri);

        GridBagConstraints kanan = new GridBagConstraints();
        kanan.gridx = 1;
        kanan.gridy = 0;
        kanan.weightx = 1;
        kanan.weighty = 1;
        kanan.fill = GridBagConstraints.BOTH;
        root.add(kartuDaftar, kanan);
        return root;
    }

    /** Kartu formulir dengan lebar tetap. */
    static RoundedPanel kartuForm(String judul, String subjudul, JComponent isi) {
        RoundedPanel kartu = FormKit.card(judul, Icons.Type.EDIT, subjudul, isi);
        kartu.setPreferredSize(new Dimension(Theme.scaled(360), Theme.scaled(480)));
        kartu.setMinimumSize(new Dimension(Theme.scaled(320), Theme.scaled(320)));
        return kartu;
    }

    /** Kartu daftar data dengan kolom pencarian. */
    static RoundedPanel kartuDaftar(String judul, String subjudul, JComponent pencarian,
            JTable tabel) {
        JPanel isi = Ui.panel(new BorderLayout(0, 10));
        if (pencarian != null) {
            isi.add(pencarian, BorderLayout.NORTH);
        }
        RoundedPanel bungkus = new RoundedPanel(new BorderLayout());
        bungkus.setFillColor(Color.WHITE);
        bungkus.setBorderColor(Theme.BORDER);
        bungkus.setArc(8);
        bungkus.setBorder(new EmptyBorder(1, 1, 1, 1));
        var scroll = Ui.scroll(tabel);
        scroll.getViewport().setBackground(Color.WHITE);
        bungkus.add(scroll, BorderLayout.CENTER);
        isi.add(bungkus, BorderLayout.CENTER);
        return FormKit.card(judul, Icons.Type.TABLE, subjudul, isi);
    }

    /** Kolom pencarian dengan tombol cari dan reset. */
    static JPanel pencarian(JTextField field, String placeholder, Runnable aksiCari,
            Runnable aksiReset) {
        JPanel baris = Ui.panel(new BorderLayout());
        JPanel kiri = Ui.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        field.setPreferredSize(new Dimension(240, 32));
        if (field instanceof com.smpn147.bimbingan.ui.PlaceholderTextField pt) {
            pt.setPlaceholder(placeholder);
        }
        AppButton cari = FormKit.secondary("Cari", Icons.Type.SEARCH);
        cari.addActionListener(e -> aksiCari.run());
        AppButton reset = FormKit.soft("Reset", Icons.Type.REFRESH);
        reset.addActionListener(e -> aksiReset.run());
        field.addActionListener(e -> aksiCari.run());
        kiri.add(field);
        kiri.add(cari);
        kiri.add(reset);
        baris.add(kiri, BorderLayout.WEST);
        return baris;
    }

    /** Label kecil berisi status/keterangan di bawah isian. */
    static JLabel keterangan(String teks) {
        JLabel label = Ui.label(teks, 9.5, Font.PLAIN, Theme.MUTED);
        label.setBorder(new EmptyBorder(4, 0, 0, 0));
        return label;
    }

    static void info(JComponent induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Informasi",
                JOptionPane.INFORMATION_MESSAGE);
    }

    static void galat(JComponent induk, Exception ex) {
        String pesan = ex.getMessage();
        JOptionPane.showMessageDialog(induk,
                pesan == null || pesan.isBlank() ? "Terjadi kesalahan pada database." : pesan,
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    static boolean konfirmasi(JComponent induk, String pesan) {
        return JOptionPane.showConfirmDialog(induk, pesan, "Konfirmasi",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Pilih item combo berdasarkan label teks (abaikan bila tidak ada). */
    static void pilihCombo(JComboBox<?> combo, Object nilai) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            Object item = combo.getItemAt(i);
            if (item != null && item.toString().equals(String.valueOf(nilai))) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    /** Isi combo dengan daftar item, jaga pilihan sebelumnya bila masih ada. */
    static <T> void isiCombo(JComboBox<T> combo, List<T> item) {
        Object sebelumnya = combo.getSelectedItem();
        combo.removeAllItems();
        for (T t : item) {
            combo.addItem(t);
        }
        if (sebelumnya != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (combo.getItemAt(i).toString().equals(sebelumnya.toString())) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
        }
        if (combo.getItemCount() > 0) {
            combo.setSelectedIndex(0);
        }
    }

    /** Ambil id dari item combo bila objeknya membawa id (record model). */
    static long idCombo(JComboBox<?> combo) {
        Object item = combo.getSelectedItem();
        if (item == null) {
            return 0;
        }
        try {
            return (long) item.getClass().getMethod("id").invoke(item);
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    /** Bersihkan seleksi tabel dan kembalikan scrollbar ke atas. */
    static void bersihkanSeleksi(JTable tabel) {
        tabel.clearSelection();
        if (tabel.getParent() != null) {
            tabel.scrollRectToVisible(new java.awt.Rectangle(0, 0, 1, 1));
        }
        tabel.setCursor(null);
        tabel.getLocation(new Point(0, 0));
    }
}
