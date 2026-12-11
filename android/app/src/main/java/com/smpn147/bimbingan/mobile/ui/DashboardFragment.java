package com.smpn147.bimbingan.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.RepositoriBimbingan;
import com.smpn147.bimbingan.mobile.model.Models.Statistik;

public class DashboardFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_dashboard, container, false);

        Button keluar = v.findViewById(R.id.btnKeluar);
        keluar.setOnClickListener(x -> {
            Session.keluar(requireContext());
            startActivity(new Intent(requireActivity(), LoginActivity.class));
            requireActivity().finish();
        });

        v.findViewById(R.id.btnLaporan).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), LaporanActivity.class)));

        v.findViewById(R.id.btnGuru).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), GuruActivity.class)));

        Db.jalankan(RepositoriBimbingan::statistik, new Db.Selesai<Statistik>() {
            @Override
            public void selesai(Statistik s) {
                if (!isAdded()) return;
                angka(v, R.id.tvSiswa, s.totalSiswa());
                angka(v, R.id.tvBimbingan, s.bimbinganBulanIni());
                angka(v, R.id.tvCatatan, s.catatanBulanIni());
                angka(v, R.id.tvPerhatian, s.siswaPerluPerhatian());
                angka(v, R.id.tvGuru, s.totalGuru());
                angka(v, R.id.tvKelas, s.totalKelas());
            }

            @Override
            public void gagal(Exception e) {
                if (isAdded()) Toast.makeText(requireContext(),
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            Db.jalankan(RepositoriBimbingan::statistik, new Db.Selesai<Statistik>() {
                @Override
                public void selesai(Statistik s) {
                    if (!isAdded()) return;
                    angka(getView(), R.id.tvSiswa, s.totalSiswa());
                    angka(getView(), R.id.tvBimbingan, s.bimbinganBulanIni());
                    angka(getView(), R.id.tvCatatan, s.catatanBulanIni());
                    angka(getView(), R.id.tvPerhatian, s.siswaPerluPerhatian());
                    angka(getView(), R.id.tvGuru, s.totalGuru());
                    angka(getView(), R.id.tvKelas, s.totalKelas());
                }

                @Override
                public void gagal(Exception e) { /* diam: sudah dilaporkan saat pertama */ }
            });
        }
    }

    private static void angka(View v, int id, long nilai) {
        ((TextView) v.findViewById(id)).setText(String.valueOf(nilai));
    }
}
