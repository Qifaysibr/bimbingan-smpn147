package com.smpn147.bimbingan.mobile.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.TahunAjaran;
import java.util.List;

/** Kelola tahun ajaran: daftar, jadikan aktif, tambah baru (selesai = mulai + 1). */
public class TahunAjaranActivity extends AppCompatActivity {

    private BarisAdapter<TahunAjaran> adapter;
    private RecyclerView recycler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tahun_ajaran);
        setTitle(R.string.kelola_tahun_ajaran);

        recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        adapter = new BarisAdapter<>(
                (judul, detail, t) -> {
                    judul.setText(t.toString());
                    detail.setText(t.aktif() ? "Aktif" : "Non-aktif");
                },
                this::konfirmasiAktifkan);
        recycler.setAdapter(adapter);

        findViewById(R.id.fab).setOnClickListener(x -> dialogTambah());
    }

    @Override
    protected void onResume() {
        super.onResume();
        muat();
    }

    private void muat() {
        Db.jalankan(Repositori::daftarTahunAjaran, new Db.Selesai<List<TahunAjaran>>() {
            @Override
            public void selesai(List<TahunAjaran> daftar) {
                if (isFinishing()) return;
                adapter.submit(daftar);
                TextView kosong = findViewById(R.id.tvKosong);
                kosong.setVisibility(daftar.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void gagal(Exception e) {
                if (!isFinishing()) Toast.makeText(TahunAjaranActivity.this,
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void konfirmasiAktifkan(TahunAjaran t) {
        if (t.aktif()) {
            Toast.makeText(this, "Tahun ajaran ini sudah aktif", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.jadikan_aktif)
                .setMessage("Aktifkan " + t.toString()
                        + "? Tahun ajaran aktif lain akan dinonaktifkan.")
                .setPositiveButton(R.string.jadikan_aktif, (d, w) ->
                        Db.jalankan(() -> {
                            Repositori.aktifkanTahunAjaran(t.id());
                            return true;
                        }, new Db.Selesai<Boolean>() {
                            @Override
                            public void selesai(Boolean r) { muat(); }

                            @Override
                            public void gagal(Exception e) {
                                Toast.makeText(TahunAjaranActivity.this,
                                        getString(R.string.muat_gagal, e.getMessage()),
                                        Toast.LENGTH_LONG).show();
                            }
                        }))
                .setNegativeButton(R.string.batal, null)
                .show();
    }

    private void dialogTambah() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);

        final EditText etMulai = new EditText(this);
        etMulai.setHint(R.string.tahun_mulai);
        etMulai.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        Spinner spSemester = new Spinner(this);
        spSemester.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"GANJIL", "GENAP"}));

        box.addView(etMulai);
        box.addView(spSemester);

        new AlertDialog.Builder(this)
                .setTitle(R.string.tambah_tahun_ajaran)
                .setView(box)
                .setPositiveButton(R.string.simpan, (d, w) -> {
                    int mulai;
                    try {
                        mulai = Integer.parseInt(etMulai.getText().toString().trim());
                    } catch (Exception e) {
                        Toast.makeText(this, "Tahun mulai tidak valid", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (mulai < 2000 || mulai > 2100) {
                        Toast.makeText(this, "Tahun mulai harus 2000–2100", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String semester = spSemester.getSelectedItem().toString();
                    Db.jalankan(() -> {
                        Repositori.simpanTahunAjaran(mulai, mulai + 1, semester);
                        return true;
                    }, new Db.Selesai<Boolean>() {
                        @Override
                        public void selesai(Boolean r) { muat(); }

                        @Override
                        public void gagal(Exception e) {
                            Toast.makeText(TahunAjaranActivity.this,
                                    getString(R.string.muat_gagal, e.getMessage()),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton(R.string.batal, null)
                .show();
    }
}
