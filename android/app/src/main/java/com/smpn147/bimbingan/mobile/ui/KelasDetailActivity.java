package com.smpn147.bimbingan.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.KelasAjaran;
import com.smpn147.bimbingan.mobile.model.Models.Siswa;
import com.smpn147.bimbingan.mobile.model.Models.TahunAjaran;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Detail kelas: siswa pada kelas-ajaran tahun ajaran AKTIF.
 * Kelas-ajaran dibuat otomatis bila belum ada. Tambah/keluarkan siswa.
 */
public class KelasDetailActivity extends AppCompatActivity {

    private BarisAdapter<Siswa> adapter;
    private TextView tvKelas;
    private View tvKosong;
    private List<Siswa> siswaDiKelas = new ArrayList<>();
    private long idKelas, idKelasAjaran;
    private String kodeKelas, namaKelas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kelas_detail);

        idKelas = getIntent().getLongExtra("id_kelas", 0);
        kodeKelas = getIntent().getStringExtra("kode_kelas");
        namaKelas = getIntent().getStringExtra("nama_kelas");

        tvKelas = findViewById(R.id.tvKelas);
        tvKosong = findViewById(R.id.tvKosong);
        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        tvKelas.setText(namaKelas + " (" + kodeKelas + ")");

        adapter = new BarisAdapter<>(
                (judul, detail, s) -> {
                    judul.setText(s.nama());
                    detail.setText("NIS " + s.nis()
                            + " • " + ("L".equals(s.jenisKelamin()) ? "Laki-laki" : "Perempuan"));
                },
                this::konfirmasiKeluarkan);
        recycler.setAdapter(adapter);

        findViewById(R.id.btnUbahKelas).setOnClickListener(x -> {
            Intent i = new Intent(this, KelasFormActivity.class);
            i.putExtra("id_kelas", idKelas);
            startActivity(i);
        });

        findViewById(R.id.fab).setOnClickListener(x -> dialogTambahSiswa());
    }

    @Override
    protected void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        Db.jalankan(() -> {
            TahunAjaran ta = Repositori.tahunAjaranAktif();
            if (ta == null) return null;

            // Cari kelas-ajaran untuk tahun aktif; buat bila belum ada.
            long idKA = 0;
            for (KelasAjaran ka : Repositori.daftarKelasAjaran(ta.id())) {
                if (ka.idKelas() == idKelas) { idKA = ka.id(); break; }
            }
            if (idKA == 0) idKA = Repositori.simpanKelasAjaran(idKelas, ta.id(), 0);
            return new Object[]{ta, idKA, Repositori.siswaDiKelasAjaran(idKA)};
        }, new Db.Selesai<Object[]>() {
            @Override
            public void selesai(Object[] r) {
                if (isFinishing()) return;
                if (r == null) {
                    idKelasAjaran = 0;
                    siswaDiKelas.clear();
                    adapter.submit(siswaDiKelas);
                    tvKosong.setVisibility(View.VISIBLE);
                    Toast.makeText(KelasDetailActivity.this,
                            getString(R.string.belum_ada_tahun_ajaran), Toast.LENGTH_LONG).show();
                    return;
                }
                TahunAjaran ta = (TahunAjaran) r[0];
                idKelasAjaran = (Long) r[1];
                @SuppressWarnings("unchecked")
                List<Siswa> siswa = (List<Siswa>) r[2];
                siswaDiKelas = siswa;
                adapter.submit(siswa);
                tvKosong.setVisibility(siswa.isEmpty() ? View.VISIBLE : View.GONE);
                tvKelas.setText(namaKelas + " (" + kodeKelas + ") — " + ta.toString());
            }

            @Override
            public void gagal(Exception e) {
                Toast.makeText(KelasDetailActivity.this,
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void dialogTambahSiswa() {
        if (idKelasAjaran == 0) {
            Toast.makeText(this, getString(R.string.belum_ada_tahun_ajaran), Toast.LENGTH_LONG).show();
            return;
        }
        Db.jalankan(() -> Repositori.daftarSiswa(null), new Db.Selesai<List<Siswa>>() {
            @Override
            public void selesai(List<Siswa> semua) {
                if (isFinishing()) return;
                Set<Long> sudah = new HashSet<>();
                for (Siswa s : siswaDiKelas) sudah.add(s.id());

                List<Siswa> kandidat = new ArrayList<>();
                for (Siswa s : semua) if (!sudah.contains(s.id())) kandidat.add(s);
                if (kandidat.isEmpty()) {
                    Toast.makeText(KelasDetailActivity.this,
                            "Semua siswa sudah ditempatkan", Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] nama = new String[kandidat.size()];
                for (int i = 0; i < kandidat.size(); i++) nama[i] = kandidat.get(i).nama();

                new AlertDialog.Builder(KelasDetailActivity.this)
                        .setTitle(R.string.tambah_siswa_kelas)
                        .setItems(nama, (d, which) ->
                                Db.jalankan(() -> {
                                    Repositori.tempatkanSiswa(kandidat.get(which).id(), idKelasAjaran);
                                    return true;
                                }, new Db.Selesai<Boolean>() {
                                    @Override
                                    public void selesai(Boolean r) { muat(); }

                                    @Override
                                    public void gagal(Exception e) {
                                        Toast.makeText(KelasDetailActivity.this,
                                                getString(R.string.muat_gagal, e.getMessage()),
                                                Toast.LENGTH_LONG).show();
                                    }
                                }))
                        .setNegativeButton(R.string.batal, null)
                        .show();
            }

            @Override
            public void gagal(Exception e) {
                Toast.makeText(KelasDetailActivity.this,
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void konfirmasiKeluarkan(Siswa s) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.keluarkan_kelas)
                .setMessage("Keluarkan " + s.nama() + " dari kelas ini?")
                .setPositiveButton(R.string.hapus, (d, w) ->
                        Db.jalankan(() -> Repositori.keluarkanDariKelas(s.id(), idKelasAjaran),
                                new Db.Selesai<Integer>() {
                                    @Override
                                    public void selesai(Integer n) { muat(); }

                                    @Override
                                    public void gagal(Exception e) {
                                        Toast.makeText(KelasDetailActivity.this,
                                                getString(R.string.muat_gagal, e.getMessage()),
                                                Toast.LENGTH_LONG).show();
                                    }
                                }))
                .setNegativeButton(R.string.batal, null)
                .show();
    }
}
