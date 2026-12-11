package com.smpn147.bimbingan.mobile.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.model.Models.Guru;
import java.util.ArrayList;
import java.util.List;

/** Adapter daftar guru (item_baris.xml). */
public class GuruAdapter extends RecyclerView.Adapter<GuruAdapter.Holder> {

    public interface OnKlik { void klik(Guru g); }

    private final List<Guru> data = new ArrayList<>();
    private final OnKlik onKlik;

    public GuruAdapter(OnKlik onKlik) { this.onKlik = onKlik; }

    public void submit(List<Guru> baru) {
        data.clear();
        if (baru != null) data.addAll(baru);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_baris, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int pos) {
        Guru g = data.get(pos);
        h.tvJudul.setText(g.nama());
        h.tvDetail.setText("NIP " + (g.nip() == null || g.nip().isEmpty() ? "-" : g.nip())
                + " • " + ("L".equals(g.jenisKelamin()) ? "Laki-laki" : "Perempuan")
                + (g.telepon() == null || g.telepon().isEmpty() ? "" : " • " + g.telepon()));
        h.itemView.setOnClickListener(x -> { if (onKlik != null) onKlik.klik(g); });
    }

    @Override
    public int getItemCount() { return data.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvJudul, tvDetail;
        Holder(@NonNull View itemView) {
            super(itemView);
            tvJudul = itemView.findViewById(R.id.tvJudul);
            tvDetail = itemView.findViewById(R.id.tvDetail);
        }
    }
}
