package com.smpn147.bimbingan.mobile.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.Guru;

/** Form tambah/ubah/hapus guru pembimbing. */
public class GuruFormActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "extra_id";

    private TextInputEditText etNip, etNama, etTelepon;
    private long id = 0;

    public static void mulai(Context context, long idGuru) {
        Intent i = new Intent(context, GuruFormActivity.class);
        i.putExtra(EXTRA_ID, idGuru);
        context.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guru_form);
        setTitle(id == 0 ? R.string.guru_baru : R.string.guru_ubah);

        id = getIntent().getLongExtra(EXTRA_ID, 0);

        etNip = findViewById(R.id.etNip);
        etNama = findViewById(R.id.etNama);
        etTelepon = findViewById(R.id.etTelepon);

        findViewById(R.id.btnSimpan).setOnClickListener(x -> simpan());

        View btnHapus = findViewById(R.id.btnHapus);
        if (id > 0 && Session.isAdmin(this)) {
            btnHapus.setVisibility(View.VISIBLE);
            btnHapus.setOnClickListener(x -> konfirmasiHapus());
        }

        if (id > 0) muat();
    }

    private void muat() {
        Db.jalankan(() -> Repositori.daftarGuru().stream()
                        .filter(g -> g.id() == id).findFirst().orElse(null),
                new Db.Selesai<Guru>() {
                    @Override
                    public void selesai(Guru g) {
                        if (isFinishing()) return;
                        if (g == null) {
                            Toast.makeText(GuruFormActivity.this,
                                    "Guru tidak ditemukan", Toast.LENGTH_SHORT).show();
                            finish();
                            return;
                        }
                        etNip.setText(g.nip());
                        etNama.setText(g.nama());
                        etTelepon.setText(g.telepon());
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(GuruFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void simpan() {
        String nama = teks(etNama);
        if (nama.isEmpty()) {
            Toast.makeText(this, "Nama wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        findViewById(R.id.btnSimpan).setEnabled(false);
        Db.jalankan(() -> {
            Guru g = new Guru(id, teks(etNip), nama, "L", teks(etTelepon), "");
            return id > 0 ? Repositori.ubahGuru(g) : Repositori.simpanGuru(g);
        }, new Db.Selesai<Long>() {
            @Override
            public void selesai(Long r) {
                Toast.makeText(GuruFormActivity.this,
                        getString(R.string.tersimpan), Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void gagal(Exception e) {
                findViewById(R.id.btnSimpan).setEnabled(true);
                Toast.makeText(GuruFormActivity.this,
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void konfirmasiHapus() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.guru_hapus)
                .setMessage("Hapus guru ini? Bimbingan terkait ikut terhapus.")
                .setPositiveButton(R.string.hapus, (d, w) ->
                        Db.jalankan(() -> Repositori.hapusGuru(id), new Db.Selesai<Integer>() {
                            @Override
                            public void selesai(Integer r) {
                                Toast.makeText(GuruFormActivity.this,
                                        getString(R.string.terhapus), Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void gagal(Exception e) {
                                Toast.makeText(GuruFormActivity.this,
                                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                            }
                        }))
                .setNegativeButton(R.string.batal, null)
                .show();
    }

    private static String teks(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
