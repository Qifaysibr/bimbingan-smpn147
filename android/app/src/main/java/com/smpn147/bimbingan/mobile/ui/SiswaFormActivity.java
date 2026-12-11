package com.smpn147.bimbingan.mobile.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.Siswa;
import java.time.LocalDate;

public class SiswaFormActivity extends AppCompatActivity {

    private TextInputEditText etNis, etNisn, etNama, etTempat, etTgl, etAlamat, etTelp;
    private MaterialAutoCompleteTextView actJk, actStatus;
    private long id = 0;
    private LocalDate tanggalLahir;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_siswa_form);

        id = getIntent().getLongExtra("id", 0);
        setTitle(id > 0 ? R.string.siswa_ubah : R.string.siswa_baru);

        etNis    = findViewById(R.id.etNis);
        etNisn   = findViewById(R.id.etNisn);
        etNama   = findViewById(R.id.etNama);
        etTempat = findViewById(R.id.etTempat);
        etTgl    = findViewById(R.id.etTgl);
        etAlamat = findViewById(R.id.etAlamat);
        etTelp   = findViewById(R.id.etTelp);
        actJk     = findViewById(R.id.actJk);
        actStatus = findViewById(R.id.actStatus);

        actJk.setSimpleItems(new String[]{"L", "P"});
        actStatus.setSimpleItems(new String[]{"AKTIF", "LULUS", "PINDAH"});
        actJk.setText("L", false);
        actStatus.setText("AKTIF", false);

        tanggalLahir = LocalDate.now().minusYears(13);
        perbaruiTampilanTanggal();
        etTgl.setOnClickListener(x -> Tanggal.pilih(this, tanggalLahir, t -> {
            tanggalLahir = t;
            perbaruiTampilanTanggal();
        }));

        findViewById(R.id.btnSimpan).setOnClickListener(v -> simpan());
        View btnHapus = findViewById(R.id.btnHapus);
        if (id > 0 && Session.isAdmin(this)) {
            btnHapus.setVisibility(View.VISIBLE);
            btnHapus.setOnClickListener(v -> {
                Db.jalankan(() -> Repositori.hapusSiswa(id), new Db.Selesai<Integer>() {
                    @Override public void selesai(Integer n) { selesaiDenganPesan("Terhapus"); }
                    @Override public void gagal(Exception e) {
                        Toast.makeText(SiswaFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
            });
        }

        if (id > 0) muat();
    }

    private void muat() {
        Db.jalankan(() -> Repositori.siswaById(id), new Db.Selesai<Siswa>() {
            @Override
            public void selesai(Siswa s) {
                if (s == null || isFinishing()) return;
                etNis.setText(s.nis());
                etNisn.setText(s.nisn());
                etNama.setText(s.nama());
                actJk.setText(s.jenisKelamin(), false);
                etTempat.setText(s.tempatLahir());
                etAlamat.setText(s.alamat());
                etTelp.setText(s.noTelepon());
                actStatus.setText(s.status(), false);
                if (s.tanggalLahir() != null) {
                    tanggalLahir = s.tanggalLahir();
                    perbaruiTampilanTanggal();
                }
            }

            @Override
            public void gagal(Exception e) {
                Toast.makeText(SiswaFormActivity.this,
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void simpan() {
        String nis = teks(etNis), nama = teks(etNama);
        if (nis.isEmpty() || nama.isEmpty()) {
            Toast.makeText(this, "NIS dan nama wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        Siswa s = new Siswa(id, nis, teks(etNisn), nama,
                actJk.getText().toString(), teks(etTempat), tanggalLahir,
                teks(etAlamat), teks(etTelp), actStatus.getText().toString());

        findViewById(R.id.btnSimpan).setEnabled(false);
        Db.jalankan(() -> id > 0 ? Repositori.ubahSiswa(s) : Repositori.simpanSiswa(s),
                new Db.Selesai<Long>() {
                    @Override public void selesai(Long r) { selesaiDenganPesan("Tersimpan"); }
                    @Override public void gagal(Exception e) {
                        findViewById(R.id.btnSimpan).setEnabled(true);
                        Toast.makeText(SiswaFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void selesaiDenganPesan(String pesan) {
        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void perbaruiTampilanTanggal() {
        etTgl.setText(Tanggal.fmt(tanggalLahir));
    }

    private static String teks(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
