package com.smpn147.bimbingan.mobile.ui;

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
import com.smpn147.bimbingan.mobile.db.RepositoriBimbingan;
import com.smpn147.bimbingan.mobile.model.Models.CatatanPerilaku;
import com.smpn147.bimbingan.mobile.model.Models.Siswa;
import com.smpn147.bimbingan.mobile.model.Models.StatusPerilaku;
import java.time.LocalDate;
import java.util.List;

public class PerilakuFormActivity extends AppCompatActivity {

    private MaterialAutoCompleteTextView actSiswa, actStatus;
    private TextInputEditText etTanggal, etDeskripsi, etTindak;
    private List<Siswa> siswaList;
    private List<StatusPerilaku> statusList;
    private long id = 0;
    private LocalDate tanggal = LocalDate.now();
    private boolean modeUbah = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perilaku_form);
        setTitle(id > 0 ? R.string.perilaku_ubah : R.string.perilaku_baru);

        id = getIntent().getLongExtra("id", 0);
        modeUbah = id > 0;

        actSiswa   = findViewById(R.id.actSiswa);
        actStatus  = findViewById(R.id.actStatus);
        etTanggal  = findViewById(R.id.etTanggal);
        etDeskripsi = findViewById(R.id.etDeskripsi);
        etTindak   = findViewById(R.id.etTindak);

        perbaruiTanggal();
        etTanggal.setOnClickListener(x -> Tanggal.pilih(this, tanggal, t -> {
            tanggal = t;
            perbaruiTanggal();
        }));

        findViewById(R.id.btnSimpan).setOnClickListener(v -> simpan());
        muatReferensi();
        if (modeUbah) muat();
    }

    private void muatReferensi() {
        Db.jalankan(() -> new Object[]{Repositori.daftarSiswa(null),
                        RepositoriBimbingan.daftarStatusPerilaku()},
                new Db.Selesai<Object[]>() {
                    @Override
                    public void selesai(Object[] r) {
                        if (isFinishing()) return;
                        @SuppressWarnings("unchecked")
                        List<Siswa> s = (List<Siswa>) r[0];
                        @SuppressWarnings("unchecked")
                        List<StatusPerilaku> sp = (List<StatusPerilaku>) r[1];
                        siswaList = s; statusList = sp;

                        String[] nS = new String[s.size()];
                        for (int i = 0; i < s.size(); i++) nS[i] = s.get(i).nama();
                        actSiswa.setSimpleItems(nS);

                        String[] nP = new String[sp.size()];
                        for (int i = 0; i < sp.size(); i++) nP[i] = sp.get(i).toString();
                        actStatus.setSimpleItems(nP);

                        actSiswa.setEnabled(!modeUbah);
                        actStatus.setEnabled(!modeUbah);
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(PerilakuFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void muat() {
        Db.jalankan(() -> { return RepositoriBimbingan.catatanById(id); },
                new Db.Selesai<CatatanPerilaku>() {
                    @Override
                    public void selesai(CatatanPerilaku c) {
                        if (c == null || isFinishing()) return;
                        tanggal = c.tanggalKejadian();
                        perbaruiTanggal();
                        etDeskripsi.setText(c.deskripsi());
                        etTindak.setText(c.tindakLanjut());
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(PerilakuFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void simpan() {
        String deskripsi = teks(etDeskripsi);
        if (deskripsi.isEmpty()) {
            Toast.makeText(this, "Deskripsi wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        findViewById(R.id.btnSimpan).setEnabled(false);
        if (modeUbah) {
            Db.jalankan(() -> RepositoriBimbingan.ubahCatatan(id, tanggal, deskripsi, teks(etTindak)),
                    new Db.Selesai<Integer>() {
                        @Override public void selesai(Integer n) { PerilakuFormActivity.this.selesai("Tersimpan"); }
                        @Override public void gagal(Exception e) {
                            findViewById(R.id.btnSimpan).setEnabled(true);
                            Toast.makeText(PerilakuFormActivity.this,
                                    getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                        }
                    });
            return;
        }

        if (siswaList == null || statusList == null
                || actSiswa.getText() == null || actSiswa.getText().length() == 0) {
            findViewById(R.id.btnSimpan).setEnabled(true);
            Toast.makeText(this, "Referensi belum selesai dimuat", Toast.LENGTH_SHORT).show();
            return;
        }
        Siswa s = null;
        for (Siswa x : siswaList) {
            if (x.nama().equals(actSiswa.getText().toString())) { s = x; break; }
        }
        StatusPerilaku sp = null;
        for (StatusPerilaku x : statusList) {
            if (x.toString().equals(actStatus.getText().toString())) { sp = x; break; }
        }
        if (s == null || sp == null) {
            findViewById(R.id.btnSimpan).setEnabled(true);
            Toast.makeText(this, "Pilih siswa dan status perilaku", Toast.LENGTH_SHORT).show();
            return;
        }
        long idGuru = Session.idGuru(this);
        if (idGuru <= 0) {
            findViewById(R.id.btnSimpan).setEnabled(true);
            Toast.makeText(this, "Akun ini tidak terhubung ke data guru", Toast.LENGTH_LONG).show();
            return;
        }
        // lambda butuh variabel final/effectively final
        final Siswa siswa = s;
        final StatusPerilaku status = sp;
        Db.jalankan(() -> RepositoriBimbingan.simpanCatatan(siswa.id(), idGuru, status.id(),
                        tanggal, deskripsi, teks(etTindak)),
                new Db.Selesai<Long>() {
                    @Override public void selesai(Long r) { PerilakuFormActivity.this.selesai("Tersimpan"); }
                    @Override public void gagal(Exception e) {
                        findViewById(R.id.btnSimpan).setEnabled(true);
                        Toast.makeText(PerilakuFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void selesai(String pesan) {
        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void perbaruiTanggal() {
        etTanggal.setText(Tanggal.fmt(tanggal));
    }

    private static String teks(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
