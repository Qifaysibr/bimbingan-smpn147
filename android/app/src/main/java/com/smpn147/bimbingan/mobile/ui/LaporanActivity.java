package com.smpn147.bimbingan.mobile.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.RepositoriBimbingan;
import com.smpn147.bimbingan.mobile.model.Models.Bimbingan;
import com.smpn147.bimbingan.mobile.model.Models.RekapPerilaku;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Laporan: rekap perilaku per siswa & bimbingan per rentang tanggal + ekspor CSV. */
public class LaporanActivity extends AppCompatActivity {

    private static final int JENIS_PERILAKU = 0;
    private static final int JENIS_BIMBINGAN = 1;

    private MaterialAutoCompleteTextView actJenis;
    private TextInputEditText etMulai, etSelesai;
    private View boxRentang, tvKosong;
    private BarisAdapter<String[]> adapter;
    private RecyclerView recycler;

    private List<RekapPerilaku> rekap;
    private List<Bimbingan> bim;
    private LocalDate tMulai, tSelesai;
    private int jenis = JENIS_PERILAKU;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_laporan);
        setTitle(R.string.laporan);

        actJenis   = findViewById(R.id.actJenis);
        etMulai    = findViewById(R.id.etMulai);
        etSelesai  = findViewById(R.id.etSelesai);
        boxRentang = findViewById(R.id.boxRentang);
        tvKosong   = findViewById(R.id.tvKosong);
        recycler   = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        actJenis.setSimpleItems(new String[]{
                getString(R.string.laporan_perilaku), getString(R.string.laporan_bimbingan)});
        actJenis.setText(getString(R.string.laporan_perilaku), false);
        actJenis.setOnItemClickListener((p, v, pos, id) -> {
            jenis = pos;
            boxRentang.setVisibility(jenis == JENIS_BIMBINGAN ? View.VISIBLE : View.GONE);
            muat();
        });

        tMulai = LocalDate.now().withDayOfMonth(1);
        tSelesai = LocalDate.now();
        perbaruiTanggal();
        etMulai.setOnClickListener(x -> Tanggal.pilih(this, tMulai, t -> {
            tMulai = t; perbaruiTanggal(); if (jenis == JENIS_BIMBINGAN) muat();
        }));
        etSelesai.setOnClickListener(x -> Tanggal.pilih(this, tSelesai, t -> {
            tSelesai = t; perbaruiTanggal(); if (jenis == JENIS_BIMBINGAN) muat();
        }));

        adapter = new BarisAdapter<>(
                (judul, detail, b) -> { judul.setText(b[0]); detail.setText(b[1]); },
                null);
        recycler.setAdapter(adapter);

        findViewById(R.id.btnEkspor).setOnClickListener(v -> ekspor());
    }

    @Override
    protected void onResume() {
        super.onResume();
        muat();
    }

    private void perbaruiTanggal() {
        etMulai.setText(Tanggal.fmt(tMulai));
        etSelesai.setText(Tanggal.fmt(tSelesai));
    }

    private void muat() {
        Db.jalankan(() -> jenis == JENIS_BIMBINGAN
                        ? (Object) RepositoriBimbingan.daftarBimbinganRentang(tMulai, tSelesai)
                        : (Object) RepositoriBimbingan.rekapPerilaku(0),
                new Db.Selesai<Object>() {
                    @Override
                    public void selesai(Object r) {
                        if (isFinishing()) return;
                        if (jenis == JENIS_BIMBINGAN) {
                            @SuppressWarnings("unchecked")
                            List<Bimbingan> daftar = (List<Bimbingan>) r;
                            bim = daftar; rekap = null;
                            tampilkan(barisEmpty(daftar.size()) ? new ArrayList<>() : barisBimbingan(daftar));
                        } else {
                            @SuppressWarnings("unchecked")
                            List<RekapPerilaku> daftar = (List<RekapPerilaku>) r;
                            rekap = daftar; bim = null;
                            tampilkan(barisRekap(daftar));
                        }
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(LaporanActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private boolean barisEmpty(int n) { return n == 0; }

    private List<String[]> barisRekap(List<RekapPerilaku> daftar) {
        List<String[]> baris = new ArrayList<>();
        baris.add(new String[]{"Nama", "Jumlah Catatan", "Poin"});
        for (RekapPerilaku r : daftar) {
            baris.add(new String[]{
                    r.nama(), String.valueOf(r.jumlah()), String.valueOf(r.poin())});
        }
        return baris;
    }

    private List<String[]> barisBimbingan(List<Bimbingan> daftar) {
        List<String[]> baris = new ArrayList<>();
        baris.add(new String[]{"Tanggal", "Siswa", "Guru", "Jenis", "Tujuan",
                "Catatan", "Hasil", "Tindak Lanjut", "Status"});
        for (Bimbingan b : daftar) {
            baris.add(new String[]{Tanggal.fmt(b.tanggal()), b.namaSiswa(), b.namaGuru(),
                    b.jenisBimbingan(), b.tujuan(), b.catatan(), b.hasil(),
                    b.tindakLanjut(), b.status()});
        }
        return baris;
    }

    private void tampilkan(List<String[]> data) {
        List<String[]> tampil = data.size() > 1 ? data.subList(1, data.size()) : new ArrayList<>();
        adapter.submit(tampil);
        tvKosong.setVisibility(tampil.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void ekspor() {
        List<String[]> data;
        String namaFile;
        if (jenis == JENIS_BIMBINGAN) {
            if (bim == null) {
                Toast.makeText(this, "Data belum dimuat", Toast.LENGTH_SHORT).show();
                return;
            }
            data = barisBimbingan(bim);
            namaFile = "laporan_bimbingan_" + tMulai + "_" + tSelesai + ".csv";
        } else {
            if (rekap == null) {
                Toast.makeText(this, "Data belum dimuat", Toast.LENGTH_SHORT).show();
                return;
            }
            data = barisRekap(rekap);
            namaFile = "laporan_perilaku.csv";
        }

        findViewById(R.id.btnEkspor).setEnabled(false);
        Db.jalankan(() -> {
            File f = Csv.simpan(this, namaFile, Csv.bangun(data));
            return f.getAbsolutePath();
        }, new Db.Selesai<String>() {
            @Override
            public void selesai(String path) {
                findViewById(R.id.btnEkspor).setEnabled(true);
                Toast.makeText(LaporanActivity.this,
                        getString(R.string.csv_tersimpan, path), Toast.LENGTH_LONG).show();
                try {
                    File dir = getExternalFilesDir("laporan");
                    if (dir != null) Csv.bagikan(LaporanActivity.this, new File(dir, namaFile));
                } catch (Exception e) {
                    // Berbagi opsional; berkas sudah tersimpan.
                }
            }

            @Override
            public void gagal(Exception e) {
                findViewById(R.id.btnEkspor).setEnabled(true);
                Toast.makeText(LaporanActivity.this,
                        getString(R.string.ekspor_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }
}
