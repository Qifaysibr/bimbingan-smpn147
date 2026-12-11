package com.smpn147.bimbingan.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.RepositoriBimbingan;
import com.smpn147.bimbingan.mobile.model.Models.CatatanPerilaku;
import java.util.List;

public class PerilakuFragment extends Fragment {

    private BarisAdapter<CatatanPerilaku> adapter;
    private List<CatatanPerilaku> semua;
    private EditText etCari;
    private TextView tvKosong;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_perilaku, container, false);
        etCari = v.findViewById(R.id.etCari);
        tvKosong = v.findViewById(R.id.tvKosong);
        RecyclerView recycler = v.findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new BarisAdapter<>(
                (judul, detail, c) -> {
                    int warna = "POSITIF".equals(c.kategori()) ? R.color.kategori_positif
                            : "PERHATIAN".equals(c.kategori()) ? R.color.kategori_perhatian
                            : R.color.kategori_pelanggaran;
                    judul.setTextColor(ContextCompat.getColor(requireContext(), warna));
                    judul.setText(Tanggal.fmt(c.tanggalKejadian()) + " • " + c.kodeStatus()
                            + " (" + (c.poin() >= 0 ? "+" : "") + c.poin() + ")");
                    detail.setText(c.namaSiswa() + " — " + c.namaStatus()
                            + (c.deskripsi().isEmpty() ? "" : "\n" + c.deskripsi()));
                },
                this::tampilkanOpsi);
        recycler.setAdapter(adapter);

        etCari.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) { saring(); }
        });

        v.findViewById(R.id.fab).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), PerilakuFormActivity.class)));

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        Db.jalankan(() -> RepositoriBimbingan.daftarCatatan(0, 0),
                new Db.Selesai<List<CatatanPerilaku>>() {
                    @Override
                    public void selesai(List<CatatanPerilaku> hasil) {
                        if (!isAdded()) return;
                        semua = hasil;
                        saring();
                    }

                    @Override
                    public void gagal(Exception e) {
                        if (isAdded()) Toast.makeText(requireContext(),
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saring() {
        if (semua == null) return;
        String kata = etCari.getText().toString().toLowerCase();
        java.util.stream.Stream<CatatanPerilaku> aliran = semua.stream();
        if (!kata.isBlank()) {
            aliran = aliran.filter(c -> c.namaSiswa().toLowerCase().contains(kata)
                    || c.namaStatus().toLowerCase().contains(kata)
                    || c.deskripsi().toLowerCase().contains(kata));
        }
        List<CatatanPerilaku> hasil = aliran.collect(java.util.stream.Collectors.toList());
        adapter.submit(hasil);
        tvKosong.setVisibility(hasil.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void tampilkanOpsi(CatatanPerilaku c) {
        boolean bolehUbah = Session.isAdmin(requireContext())
                || Session.isGuruBk(requireContext())
                || c.idGuru() == Session.idGuru(requireContext());
        if (!bolehUbah) {
            Toast.makeText(requireContext(), "Hanya pembuat/ADMIN dapat mengubah",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(c.namaSiswa())
                .setItems(new String[]{getString(R.string.ubah), getString(R.string.hapus)},
                        (d, which) -> {
                            if (which == 0) {
                                Intent i = new Intent(requireContext(), PerilakuFormActivity.class);
                                i.putExtra("id", c.id());
                                startActivity(i);
                            } else {
                                Db.jalankan(() -> RepositoriBimbingan.hapusCatatan(c.id()),
                                        new Db.Selesai<Integer>() {
                                            @Override public void selesai(Integer n) { muat(); }
                                            @Override public void gagal(Exception e) {
                                                if (isAdded()) Toast.makeText(requireContext(),
                                                        getString(R.string.muat_gagal, e.getMessage()),
                                                        Toast.LENGTH_LONG).show();
                                            }
                                        });
                            }
                        }).show();
    }
}
