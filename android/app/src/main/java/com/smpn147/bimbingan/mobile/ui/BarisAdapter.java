package com.smpn147.bimbingan.mobile.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.smpn147.bimbingan.mobile.R;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Adapter generik untuk item_baris.xml (tvJudul + tvDetail). */
public class BarisAdapter<T> extends RecyclerView.Adapter<BarisAdapter.VH<T>> {

    public interface Ikat<T> {
        void ikat(TextView judul, TextView detail, T item);
    }

    private final List<T> data = new ArrayList<>();
    private final Ikat<T> ikat;
    private final Consumer<T> klik;

    public BarisAdapter(Ikat<T> ikat, Consumer<T> klik) {
        this.ikat = ikat;
        this.klik = klik;
    }

    public void submit(List<T> baru) {
        data.clear();
        if (baru != null) data.addAll(baru);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH<T> onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_baris, parent, false);
        return new VH<>(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH<T> h, int pos) {
        T item = data.get(pos);
        ikat.ikat(h.judul, h.detail, item);
        if (h.avatar != null) {
            h.avatar.setText(inisial(h.judul.getText().toString()));
        }
        h.itemView.setOnClickListener(x -> { if (klik != null) klik.accept(item); });
    }

    /** Huruf pertama judul untuk avatar ("Budi Santoso" -> "B"). */
    private static String inisial(String teks) {
        for (int i = 0; i < teks.length(); i++) {
            char c = teks.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                return String.valueOf(Character.toUpperCase(c));
            }
        }
        return "?";
    }

    @Override
    public int getItemCount() { return data.size(); }

    static class VH<T> extends RecyclerView.ViewHolder {
        final TextView judul, detail, avatar;
        VH(@NonNull View itemView) {
            super(itemView);
            judul = itemView.findViewById(R.id.tvJudul);
            detail = itemView.findViewById(R.id.tvDetail);
            avatar = itemView.findViewById(R.id.tvAvatar);
        }
    }
}
