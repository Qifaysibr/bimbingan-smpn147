package com.smpn147.bimbingan.mobile.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.RepositoriSosiometri;

import java.util.ArrayList;
import java.util.List;

/** Daftar kegiatan sosiometri; ketuk untuk membuka diagram. */
public class SosiometriActivity extends AppCompatActivity {

    private Adapter adapter;
    private View tvKosong;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sosiometri);
        setTitle(R.string.sosiometri);

        com.google.android.material.appbar.MaterialToolbar toolbar =
                findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.sosiometri);
        toolbar.setSubtitle(R.string.sosiometri_sub);
        toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new Adapter();
        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        tvKosong = findViewById(R.id.tvKosong);
    }

    @Override
    protected void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        Db.jalankan(RepositoriSosiometri::daftarKegiatan,
                new Db.Selesai<List<RepositoriSosiometri.Kegiatan>>() {
                    @Override
                    public void selesai(List<RepositoriSosiometri.Kegiatan> daftar) {
                        adapter.submit(daftar);
                        tvKosong.setVisibility(
                                daftar == null || daftar.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(SosiometriActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private class Holder extends RecyclerView.ViewHolder {
        final TextView judul, detail;
        Holder(View v) {
            super(v);
            judul = v.findViewById(R.id.tvJudul);
            detail = v.findViewById(R.id.tvDetail);
        }
    }

    private class Adapter extends RecyclerView.Adapter<Holder> {
        private final List<RepositoriSosiometri.Kegiatan> data = new ArrayList<>();

        void submit(List<RepositoriSosiometri.Kegiatan> baru) {
            data.clear();
            if (baru != null) data.addAll(baru);
            notifyDataSetChanged();
        }

        @Override
        public Holder onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            View v = getLayoutInflater().inflate(R.layout.item_baris, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(Holder h, int pos) {
            RepositoriSosiometri.Kegiatan k = data.get(pos);
            h.judul.setText(k.nama());
            h.detail.setText(getString(R.string.sosiometri_detail_item,
                    Tanggal.formatIndonesia(k.tanggal()), k.status(),
                    k.jumlahResponden(), k.jumlahPertanyaan()));
            h.itemView.setOnClickListener(v ->
                    DiagramSosiometriActivity.mulai(SosiometriActivity.this, k.id(), k.nama()));
        }

        @Override
        public int getItemCount() { return data.size(); }
    }
}
