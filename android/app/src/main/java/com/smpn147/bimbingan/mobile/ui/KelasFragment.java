package com.smpn147.bimbingan.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.Guru;
import com.smpn147.bimbingan.mobile.model.Models.Kelas;
import com.smpn147.bimbingan.mobile.model.Models.TahunAjaran;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tab Kelas: daftar kelas + status tahun ajaran aktif + pintu ke manajemen TA. */
public class KelasFragment extends Fragment {

    private BarisAdapter<Kelas> adapter;
    private TextView tvTahunAktif;
    private View tvKosong;
    private Map<Long, String> namaGuru = new HashMap<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_kelas, container, false);
        tvTahunAktif = v.findViewById(R.id.tvTahunAktif);
        tvKosong = v.findViewById(R.id.tvKosong);
        RecyclerView recycler = v.findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new BarisAdapter<>(
                (judul, detail, k) -> {
                    judul.setText(k.namaKelas() + " (" + k.kodeKelas() + ")");
                    String wali = namaGuru.containsKey(k.idWali())
                            ? namaGuru.get(k.idWali()) : getString(R.string.tanpa_wali);
                    detail.setText("Tingkat " + k.tingkat() + " • Wali: " + wali);
                },
                k -> {
                    Intent i = new Intent(requireContext(), KelasDetailActivity.class);
                    i.putExtra("id_kelas", k.id());
                    i.putExtra("kode_kelas", k.kodeKelas());
                    i.putExtra("nama_kelas", k.namaKelas());
                    startActivity(i);
                });
        recycler.setAdapter(adapter);

        v.findViewById(R.id.btnKelolaTA).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), TahunAjaranActivity.class)));
        v.findViewById(R.id.fab).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), KelasFormActivity.class)));

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        Db.jalankan(() -> new Object[]{
                        Repositori.daftarKelas(),
                        Repositori.daftarGuru(),
                        Repositori.tahunAjaranAktif()},
                new Db.Selesai<Object[]>() {
                    @Override
                    public void selesai(Object[] r) {
                        if (!isAdded()) return;
                        @SuppressWarnings("unchecked")
                        List<Kelas> kelas = (List<Kelas>) r[0];
                        @SuppressWarnings("unchecked")
                        List<Guru> guru = (List<Guru>) r[1];
                        TahunAjaran ta = (TahunAjaran) r[2];

                        namaGuru.clear();
                        for (Guru g : guru) namaGuru.put(g.id(), g.nama());

                        adapter.submit(kelas);
                        tvKosong.setVisibility(kelas.isEmpty() ? View.VISIBLE : View.GONE);
                        tvTahunAktif.setText(ta == null
                                ? getString(R.string.belum_ada_tahun_ajaran) : ta.toString());
                    }

                    @Override
                    public void gagal(Exception e) {
                        if (isAdded()) Toast.makeText(requireContext(),
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }
}
