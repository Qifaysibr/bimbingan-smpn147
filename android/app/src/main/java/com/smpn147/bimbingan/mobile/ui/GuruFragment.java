package com.smpn147.bimbingan.mobile.ui;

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
import java.util.List;

/** Daftar guru: kelola data guru pembimbing. */
public class GuruFragment extends Fragment {

    private BarisAdapter<Guru> adapter;
    private TextView tvKosong;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.activity_guru, container, false);
        tvKosong = v.findViewById(R.id.tvKosong);
        RecyclerView recycler = v.findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new BarisAdapter<>(
                (judul, detail, g) -> {
                    judul.setText(g.nama());
                    detail.setText("NIP " + (g.nip() == null || g.nip().isEmpty() ? "-" : g.nip())
                            + " • " + ("L".equals(g.jenisKelamin()) ? "Laki-laki" : "Perempuan")
                            + (g.telepon() == null || g.telepon().isEmpty() ? "" : " • " + g.telepon()));
                },
                g -> GuruFormActivity.mulai(requireContext(), g.id()));
        recycler.setAdapter(adapter);

        v.findViewById(R.id.fab).setOnClickListener(x ->
                GuruFormActivity.mulai(requireContext(), 0));

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        Db.jalankan(Repositori::daftarGuru, new Db.Selesai<List<Guru>>() {
            @Override
            public void selesai(List<Guru> daftar) {
                if (!isAdded()) return;
                adapter.submit(daftar);
                tvKosong.setVisibility(daftar == null || daftar.isEmpty()
                        ? View.VISIBLE : View.GONE);
            }

            @Override
            public void gagal(Exception e) {
                if (isAdded()) Toast.makeText(requireContext(),
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }
}
