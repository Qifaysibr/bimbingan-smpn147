package com.smpn147.bimbingan.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.Siswa;
import java.util.List;

public class SiswaFragment extends Fragment {

    private final Handler debounce = new Handler(Looper.getMainLooper());
    private BarisAdapter<Siswa> adapter;
    private EditText etCari;
    private TextView tvKosong;
    private Runnable tunda;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_siswa, container, false);
        etCari = v.findViewById(R.id.etCari);
        tvKosong = v.findViewById(R.id.tvKosong);
        RecyclerView recycler = v.findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new BarisAdapter<>(
                (judul, detail, s) -> {
                    judul.setText(s.nama());
                    detail.setText("NIS " + s.nis()
                            + (s.nisn().isEmpty() ? "" : " • NISN " + s.nisn())
                            + " • " + ("L".equals(s.jenisKelamin()) ? "Laki-laki" : "Perempuan")
                            + " • " + s.status());
                },
                this::tampilkanOpsi);

        recycler.setAdapter(adapter);

        etCari.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                if (tunda != null) debounce.removeCallbacks(tunda);
                tunda = () -> muat(s.toString());
                debounce.postDelayed(tunda, 300);
            }
        });

        v.findViewById(R.id.fab).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), SiswaFormActivity.class)));

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        muat(etCari.getText().toString());
    }

    private void muat(String kata) {
        Db.jalankan(() -> Repositori.daftarSiswa(kata), new Db.Selesai<List<Siswa>>() {
            @Override
            public void selesai(List<Siswa> hasil) {
                if (!isAdded()) return;
                adapter.submit(hasil);
                tvKosong.setVisibility(hasil.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void gagal(Exception e) {
                if (isAdded()) Toast.makeText(requireContext(),
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void tampilkanOpsi(Siswa s) {
        String[] opsi = Session.isAdmin(requireContext())
                ? new String[]{getString(R.string.ubah), getString(R.string.hapus)}
                : new String[]{getString(R.string.ubah)};
        new AlertDialog.Builder(requireContext())
                .setTitle(s.nama())
                .setItems(opsi, (d, which) -> {
                    if (which == 0) {
                        Intent i = new Intent(requireContext(), SiswaFormActivity.class);
                        i.putExtra("id", s.id());
                        startActivity(i);
                    } else {
                        konfirmasiHapus(s);
                    }
                }).show();
    }

    private void konfirmasiHapus(Siswa s) {
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.hapus))
                .setMessage("Hapus " + s.nama() + "?")
                .setPositiveButton(R.string.hapus, (d, w) ->
                        Db.jalankan(() -> Repositori.hapusSiswa(s.id()), new Db.Selesai<Integer>() {
                            @Override
                            public void selesai(Integer n) {
                                if (isAdded()) {
                                    Toast.makeText(requireContext(), "Terhapus", Toast.LENGTH_SHORT).show();
                                    muat(etCari.getText().toString());
                                }
                            }

                            @Override
                            public void gagal(Exception e) {
                                if (isAdded()) Toast.makeText(requireContext(),
                                        getString(R.string.muat_gagal, e.getMessage()),
                                        Toast.LENGTH_LONG).show();
                            }
                        }))
                .setNegativeButton(R.string.batal, null)
                .show();
    }
}
