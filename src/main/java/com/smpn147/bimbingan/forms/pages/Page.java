package com.smpn147.bimbingan.forms.pages;

import javax.swing.JComponent;

/** Kontrak halaman yang dapat ditampilkan pada area konten aplikasi. */
public interface Page {

    /** Judul halaman, tampil pada header aplikasi. */
    String title();

    /** Deskripsi singkat halaman. */
    String subtitle();

    /** Komponen yang dipasang pada area konten. */
    JComponent view();

    /** Muat ulang data dari database (dipanggil setiap halaman ditampilkan). */
    default void refresh() {
    }
}
