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
import com.smpn147.bimbingan.mobile.db.RepositoriBimbingan;
import com.smpn147.bimbingan.mobile.model.Models.Bimbingan;
import java.util.List;

public class BimbinganFragment extends Fragment {

    private final Handler debounce = new Handler(Looper.getMainLooper());
    private BarisAdapter<Bimbingan> adapter;
    private EditText etCari;
    private TextView tvKosong;
    private Runnable tunda;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_bimbingan, container, false);
        etCari = v.findViewById(R.id.etCari);
        tvKosong = v.findViewById(R.id.tvKosong);
        RecyclerView recycler = v.findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new BarisAdapter<>(
                (judul, detail, b) -> {
                    judul.setText(Tanggal.fmt(b.tanggal()) + " • " + b.jenisBimbingan());
                    detail.setText(b.namaSiswa() + " — " + b.namaGuru()
                            + (b.tujuan().isEmpty() ? "" : "\nTujuan: " + b.tujuan()));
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
                startActivity(new Intent(requireContext(), BimbinganFormActivity.class)));

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        muat(etCari.getText().toString());
    }

    private void muat(String kata) {
        long idGuru = Session.isGuruBk(requireContext()) || Session.isAdmin(requireContext())
                ? 0 : Session.idGuru(requireContext());
        Db.jalankan(() -> RepositoriBimbingan.daftarBimbingan(kata, 0, idGuru),
                new Db.Selesai<List<Bimbingan>>() {
                    @Override
                    public void selesai(List<Bimbingan> hasil) {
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

    private void tampilkanOpsi(Bimbingan b) {
        boolean bolehHapus = Session.isAdmin(requireContext()) || Session.isGuruBk(requireContext());
        new AlertDialog.Builder(requireContext())
                .setTitle(b.namaSiswa())
                .setMessage(b.catatan())
                .setPositiveButton(R.string.ubah, (d, w) -> {
                    Intent i = new Intent(requireContext(), BimbinganFormActivity.class);
                    i.putExtra("id", b.id());
                    startActivity(i);
                })
                .setNegativeButton(R.string.batal, null)
                .show();
        if (!bolehHapus) return;
        hapusBimbingan(b);
    }

    private void hapusBimbingan(Bimbingan b) {
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.hapus))
                .setMessage("Hapus bimbingan " + b.namaSiswa() + "?")
                .setPositiveButton(R.string.hapus, (d, w) ->
                        Db.jalankan(() -> RepositoriBimbingan.hapusBimbingan(b.id()),
                                new Db.Selesai<Integer>() {
                                    @Override
                                    public void selesai(Integer n) { muat(etCari.getText().toString()); }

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
