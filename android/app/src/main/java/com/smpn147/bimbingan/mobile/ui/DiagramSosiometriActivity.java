package com.smpn147.bimbingan.mobile.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.RepositoriSosiometri;

import java.util.ArrayList;
import java.util.List;

/** Diagram sosiometri (sociogram Moreno) untuk satu kegiatan. */
public class DiagramSosiometriActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "extra_id";
    private static final String EXTRA_NAMA = "extra_nama";

    private SosiometriView diagram;
    private TextView tvRingkasan;
    private long idKegiatan;
    private String namaKegiatan;

    public static void mulai(Context c, long idSosiometri, String nama) {
        Intent i = new Intent(c, DiagramSosiometriActivity.class);
        i.putExtra(EXTRA_ID, idSosiometri);
        i.putExtra(EXTRA_NAMA, nama);
        c.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sosiometri_diagram);

        namaKegiatan = getIntent().getStringExtra(EXTRA_NAMA);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.sosiometri_diagram);
        toolbar.setSubtitle(namaKegiatan);
        toolbar.setNavigationOnClickListener(v -> finish());

        diagram = findViewById(R.id.sosiometri);
        tvRingkasan = findViewById(R.id.tvRingkasan);
        idKegiatan = getIntent().getLongExtra(EXTRA_ID, 0);

        // Tombol input vote untuk kegiatan ini.
        findViewById(R.id.btnVote).setOnClickListener(v ->
                VoteSosiometriActivity.mulai(this, idKegiatan, namaKegiatan));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Dimuat ulang saat kembali dari layar vote agar diagram ikut segar.
        muat();
    }

    private void muat() {
        Db.jalankan(() -> RepositoriSosiometri.hasil(idKegiatan),
                new Db.Selesai<RepositoriSosiometri.HasilSosiometri>() {
                    @Override
                    public void selesai(RepositoriSosiometri.HasilSosiometri hasil) {
                        if (isFinishing()) return;
                        diagram.setHasil(hasil.node(), hasil.edge());
                        tvRingkasan.setText(ringkas(hasil));
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(DiagramSosiometriActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private static String ringkas(RepositoriSosiometri.HasilSosiometri hasil) {
        long maks = 0;
        String bintang = null;
        for (RepositoriSosiometri.NodeSosiometri n : hasil.node()) {
            if (n.diterima() > maks) { maks = n.diterima(); bintang = n.nama(); }
        }
        long terisolasi = hasil.node().stream().filter(n -> n.diterima() == 0).count();
        if (bintang == null) return "Belum ada data pilihan.";
        return "Bintang kelas: " + bintang + " (" + maks + " pilihan) • "
                + terisolasi + " siswa belum dipilih";
    }
}
