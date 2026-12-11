package com.smpn147.bimbingan.mobile.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.Guru;
import com.smpn147.bimbingan.mobile.model.Models.Kelas;
import java.util.List;

/** Tambah / ubah / hapus kelas (kode, nama, tingkat 7–9, wali opsional). */
public class KelasFormActivity extends AppCompatActivity {

    private TextInputEditText etKode, etNama;
    private MaterialAutoCompleteTextView actTingkat, actWali;
    private List<Guru> guruList;
    private long id = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kelas_form);
        setTitle(id > 0 ? R.string.kelas_ubah : R.string.kelas_baru);

        id = getIntent().getLongExtra("id_kelas", 0);

        etKode = findViewById(R.id.etKode);
        etNama = findViewById(R.id.etNama);
        actTingkat = findViewById(R.id.actTingkat);
        actWali = findViewById(R.id.actWali);

        actTingkat.setSimpleItems(new String[]{"7", "8", "9"});

        findViewById(R.id.btnSimpan).setOnClickListener(v -> simpan());
        View btnHapus = findViewById(R.id.btnHapus);
        if (id > 0 && Session.isAdmin(this)) {
            btnHapus.setVisibility(View.VISIBLE);
            btnHapus.setOnClickListener(v -> konfirmasiHapus());
        }

        muat();
    }

    private void muat() {
        Db.jalankan(() -> new Object[]{Repositori.daftarGuru(),
                        id > 0 ? Repositori.daftarKelas() : null},
                new Db.Selesai<Object[]>() {
                    @Override
                    public void selesai(Object[] r) {
                        if (isFinishing()) return;
                        @SuppressWarnings("unchecked")
                        List<Guru> guru = (List<Guru>) r[0];
                        @SuppressWarnings("unchecked")
                        List<Kelas> kelas = (List<Kelas>) r[1];
                        guruList = guru;

                        String[] opsiWali = new String[guru.size() + 1];
                        opsiWali[0] = getString(R.string.tanpa_wali);
                        for (int i = 0; i < guru.size(); i++) opsiWali[i + 1] = guru.get(i).nama();
                        actWali.setSimpleItems(opsiWali);
                        actWali.setText(opsiWali[0], false);

                        if (kelas != null) {
                            for (Kelas k : kelas) {
                                if (k.id() == id) {
                                    etKode.setText(k.kodeKelas());
                                    etNama.setText(k.namaKelas());
                                    actTingkat.setText(String.valueOf(k.tingkat()), false);
                                    if (k.idWali() > 0) {
                                        for (int i = 0; i < guru.size(); i++) {
                                            if (guru.get(i).id() == k.idWali()) {
                                                actWali.setText(opsiWali[i + 1], false);
                                                break;
                                            }
                                        }
                                    }
                                    break;
                                }
                            }
                        }
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(KelasFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void simpan() {
        String kode = teks(etKode), nama = teks(etNama);
        if (kode.isEmpty() || nama.isEmpty()) {
            Toast.makeText(this, "Kode dan nama kelas wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        int tingkat;
        try {
            tingkat = Integer.parseInt(actTingkat.getText().toString());
        } catch (Exception e) {
            Toast.makeText(this, "Pilih tingkat", Toast.LENGTH_SHORT).show();
            return;
        }
        long idWali = 0;
        String pilihWali = actWali.getText() == null ? "" : actWali.getText().toString();
        if (!pilihWali.equals(getString(R.string.tanpa_wali)) && guruList != null) {
            for (Guru g : guruList) if (g.nama().equals(pilihWali)) { idWali = g.id(); break; }
        }

        findViewById(R.id.btnSimpan).setEnabled(false);
        // lambda butuh variabel final/effectively final
        final int tingkatFinal = tingkat;
        final long idWaliFinal = idWali;
        Db.jalankan(() -> id > 0
                        ? Repositori.ubahKelas(id, kode, nama, tingkatFinal, idWaliFinal)
                        : Repositori.simpanKelas(kode, nama, tingkatFinal, idWaliFinal),
                new Db.Selesai<Long>() {
                    @Override
                    public void selesai(Long r) {
                        Toast.makeText(KelasFormActivity.this,
                                getString(R.string.tersimpan), Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void gagal(Exception e) {
                        findViewById(R.id.btnSimpan).setEnabled(true);
                        Toast.makeText(KelasFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void konfirmasiHapus() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.hapus_kelas)
                .setMessage("Hapus kelas ini? Penempatan siswa pada kelas-ajaran terkait ikut terhapus.")
                .setPositiveButton(R.string.hapus, (d, w) ->
                        Db.jalankan(() -> Repositori.hapusKelas(id), new Db.Selesai<Integer>() {
                            @Override
                            public void selesai(Integer n) {
                                Toast.makeText(KelasFormActivity.this,
                                        getString(R.string.terhapus), Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void gagal(Exception e) {
                                Toast.makeText(KelasFormActivity.this,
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
