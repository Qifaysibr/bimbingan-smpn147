package com.smpn147.bimbingan.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Komponen siap pakai untuk halaman aplikasi: kartu, isian formulir, tombol,
 * dan grid dua kolom. Semua mengikuti palet {@link Theme}.
 */
public final class FormKit {

    private FormKit() {
    }

    /** Kartu putih dengan judul dan area isi. */
    public static RoundedPanel card(String title, Icons.Type icon, String subtitle,
            JComponent body) {
        RoundedPanel card = new RoundedPanel(new BorderLayout());
        card.setFillColor(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setArc(10);
        card.setBorder(new EmptyBorder(0, 0, 0, 0));
        card.add(Ui.cardHead(title, icon, subtitle, null), BorderLayout.NORTH);
        JPanel isi = Ui.panel(new BorderLayout());
        isi.setBorder(new EmptyBorder(14, 16, 16, 16));
        isi.add(body, BorderLayout.CENTER);
        card.add(isi, BorderLayout.CENTER);
        return card;
    }

    public static JLabel caption(String text) {
        return Ui.label(text, 10, Font.PLAIN, Theme.MUTED);
    }

    public static JLabel strong(String text) {
        return Ui.label(text, 11, Font.BOLD, Theme.TEXT);
    }

    public static JTextField field() {
        JTextField field = new JTextField();
        rapikanInput(field);
        return field;
    }

    public static JTextField field(String nilai) {
        JTextField field = field();
        field.setText(nilai == null ? "" : nilai);
        return field;
    }

    public static void rapikanInput(JTextField field) {
        field.setFont(Theme.font(11.5, Font.PLAIN));
        field.setForeground(Theme.TEXT);
        field.setBackground(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(5, 9, 5, 9)));
        field.setPreferredSize(new Dimension(180, Theme.scaled(32)));
    }

    public static JTextArea area(int baris) {
        JTextArea area = new JTextArea(baris, 20);
        area.setFont(Theme.font(11.5, Font.PLAIN));
        area.setForeground(Theme.TEXT);
        area.setBackground(Color.WHITE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(6, 9, 6, 9));
        return area;
    }

    public static JScrollPane areaScroll(JTextArea area, int tinggi) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setPreferredSize(new Dimension(180, tinggi));
        return scroll;
    }

    public static <T> JComboBox<T> combo(List<T> item) {
        JComboBox<T> combo = new JComboBox<>(item.toArray((T[]) new Object[0]));
        combo.setFont(Theme.font(11.5, Font.PLAIN));
        combo.setForeground(Theme.TEXT);
        combo.setBackground(Color.WHITE);
        combo.setPreferredSize(new Dimension(180, Theme.scaled(32)));
        combo.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        return combo;
    }

    public static JComboBox<String> combo(String... item) {
        JComboBox<String> combo = new JComboBox<>(item);
        combo.setFont(Theme.font(11.5, Font.PLAIN));
        combo.setForeground(Theme.TEXT);
        combo.setBackground(Color.WHITE);
        combo.setPreferredSize(new Dimension(180, Theme.scaled(32)));
        combo.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        return combo;
    }

    public static AppButton primary(String text, Icons.Type icon) {
        return new AppButton(text, icon, AppButton.Variant.PRIMARY, true);
    }

    public static AppButton secondary(String text, Icons.Type icon) {
        return new AppButton(text, icon, AppButton.Variant.SECONDARY, true);
    }

    public static AppButton danger(String text, Icons.Type icon) {
        return new AppButton(text, icon, AppButton.Variant.DANGER, true);
    }

    public static AppButton soft(String text, Icons.Type icon) {
        return new AppButton(text, icon, AppButton.Variant.SOFT, true);
    }

    /** Baris tombol aksi dengan jarak konsisten. */
    public static JPanel actions(JComponent... tombol) {
        JPanel row = Ui.panel(new BorderLayout());
        JPanel isi = Ui.panel(null);
        isi.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        for (JComponent t : tombol) {
            isi.add(t);
        }
        row.add(isi, BorderLayout.WEST);
        return row;
    }

    /** Grid isian dua kolom: label di atas komponen. */
    public static final class FormGrid extends JPanel {

        private int baris;
        private final int kolom;

        public FormGrid(int kolom) {
            super(new GridBagLayout());
            setOpaque(false);
            this.kolom = Math.max(1, kolom);
        }

        public JLabel add(String labelText, JComponent komponen) {
            return add(labelText, komponen, 1);
        }

        /** Tambah satu isian; {@code lebar} kolom yang dipakai (1..kolom). */
        public JLabel add(String labelText, JComponent komponen, int lebar) {
            int posisi = posisiBerikutnya(lebar);
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = posisi;
            gc.gridy = baris;
            gc.gridwidth = Math.min(lebar, kolom);
            gc.weightx = gc.gridwidth;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.insets = new Insets(0, posisi == 0 ? 0 : 8, 0, posisi + gc.gridwidth >= kolom ? 0 : 8);

            JPanel kotak = Ui.panel(new BorderLayout(0, 4));
            JLabel label = Ui.label(labelText, 9.5, Font.BOLD, Theme.SLATE_600);
            kotak.add(label, BorderLayout.NORTH);
            komponen.setPreferredSize(new Dimension(160, komponen.getPreferredSize().height));
            kotak.add(komponen, BorderLayout.CENTER);

            add(kotak, gc);
            maju(gc.gridwidth);
            return label;
        }

        /** Tambah komponen selebar grid (mis. tombol aksi). */
        public void addFull(JComponent komponen) {
            int posisi = posisiBerikutnya(kolom);
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = posisi;
            gc.gridy = baris;
            gc.gridwidth = Math.min(kolom, kolom - posisi);
            gc.weightx = 1;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.insets = new Insets(10, 0, 0, 0);
            add(komponen, gc);
            maju(gc.gridwidth);
        }

        private int posisiSekarang;

        private int posisiBerikutnya(int lebar) {
            if (posisiSekarang + Math.min(lebar, kolom) > kolom) {
                posisiSekarang = 0;
                baris++;
            }
            return posisiSekarang;
        }

        private void maju(int lebar) {
            posisiSekarang += lebar;
            if (posisiSekarang >= kolom) {
                posisiSekarang = 0;
                baris++;
            }
        }
    }
}
