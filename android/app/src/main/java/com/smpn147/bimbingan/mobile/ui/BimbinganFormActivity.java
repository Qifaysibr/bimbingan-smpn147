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
import com.smpn147.bimbingan.mobile.model.Models.Bimbingan;
import com.smpn147.bimbingan.mobile.model.Models.Guru;
import com.smpn147.bimbingan.mobile.model.Models.JenisBimbingan;
import com.smpn147.bimbingan.mobile.model.Models.Siswa;
import java.time.LocalDate;
import java.util.List;

public class BimbinganFormActivity extends AppCompatActivity {

    private MaterialAutoCompleteTextView actSiswa, actGuru, actJenis;
    private TextInputEditText etTanggal, etTujuan, etCatatan, etHasil, etTindak;
    private List<Siswa> siswaList;
    private List<Guru> guruList;
    private List<JenisBimbingan> jenisList;
    private long id = 0;
    private LocalDate tanggal = LocalDate.now();
    private boolean modeUbah = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bimbingan_form);

        id = getIntent().getLongExtra("id", 0);
        modeUbah = id > 0;
        setTitle(modeUbah ? R.string.bimbingan_ubah : R.string.bimbingan_baru);

        actSiswa  = findViewById(R.id.actSiswa);
        actGuru   = findViewById(R.id.actGuru);
        actJenis  = findViewById(R.id.actJenis);
        etTanggal = findViewById(R.id.etTanggal);
        etTujuan  = findViewById(R.id.etTujuan);
        etCatatan = findViewById(R.id.etCatatan);
        etHasil   = findViewById(R.id.etHasil);
        etTindak  = findViewById(R.id.etTindak);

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
        Db.jalankan(() -> new Object[]{
                        Repositori.daftarSiswa(null),
                        Repositori.daftarGuru(),
                        RepositoriBimbingan.daftarJenisBimbingan()},
                new Db.Selesai<Object[]>() {
                    @Override
                    public void selesai(Object[] r) {
                        if (isFinishing()) return;
                        @SuppressWarnings("unchecked")
                        List<Siswa> s = (List<Siswa>) r[0];
                        @SuppressWarnings("unchecked")
                        List<Guru> g = (List<Guru>) r[1];
                        @SuppressWarnings("unchecked")
                        List<JenisBimbingan> j = (List<JenisBimbingan>) r[2];
                        siswaList = s; guruList = g; jenisList = j;

                        String[] nS = new String[s.size()];
                        for (int i = 0; i < s.size(); i++) nS[i] = s.get(i).nama();
                        actSiswa.setSimpleItems(nS);

                        String[] nG = new String[g.size()];
                        for (int i = 0; i < g.size(); i++) nG[i] = g.get(i).nama();
                        actGuru.setSimpleItems(nG);

                        String[] nJ = new String[j.size()];
                        for (int i = 0; i < j.size(); i++) nJ[i] = j.get(i).nama();
                        actJenis.setSimpleItems(nJ);

                        long idGuruSesi = Session.idGuru(BimbinganFormActivity.this);
                        if (idGuruSesi > 0) {
                            for (int i = 0; i < g.size(); i++) {
                                if (g.get(i).id() == idGuruSesi) { actGuru.setText(nG[i], false); break; }
                            }
                        }
                        if (modeUbah) actSiswa.setEnabled(false);
                        actGuru.setEnabled(!modeUbah);
                        actJenis.setEnabled(!modeUbah);
                    }

                    @Override
                    public void gagal(Exception e) {
                        Toast.makeText(BimbinganFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void muat() {
        Db.jalankan(() -> RepositoriBimbingan.bimbinganById(id), new Db.Selesai<Bimbingan>() {
            @Override
            public void selesai(Bimbingan b) {
                if (b == null || isFinishing()) return;
                tanggal = b.tanggal();
                perbaruiTanggal();
                etTujuan.setText(b.tujuan());
                etCatatan.setText(b.catatan());
                etHasil.setText(b.hasil());
                etTindak.setText(b.tindakLanjut());
            }

            @Override
            public void gagal(Exception e) {
                Toast.makeText(BimbinganFormActivity.this,
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void simpan() {
        findViewById(R.id.btnSimpan).setEnabled(false);
        if (modeUbah) {
            Db.jalankan(() -> RepositoriBimbingan.ubahBimbingan(id, tanggal,
                            teks(etTujuan), teks(etCatatan), teks(etHasil), teks(etTindak)),
                    new Db.Selesai<Integer>() {
                        @Override public void selesai(Integer n) { BimbinganFormActivity.this.selesai(R.string.tersimpan); }
                        @Override public void gagal(Exception e) {
                            findViewById(R.id.btnSimpan).setEnabled(true);
                            Toast.makeText(BimbinganFormActivity.this,
                                    getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                        }
                    });
            return;
        }

        if (siswaList == null || guruList == null || jenisList == null
                || actSiswa.getText() == null || actSiswa.getText().length() == 0) {
            findViewById(R.id.btnSimpan).setEnabled(true);
            Toast.makeText(this, "Referensi belum selesai dimuat", Toast.LENGTH_SHORT).show();
            return;
        }
        Siswa s = cariSiswa(siswaList, actSiswa.getText().toString());
        Guru g = cariGuru(guruList, actGuru.getText().toString());
        JenisBimbingan j = cariJenis(jenisList, actJenis.getText().toString());
        if (s == null || g == null || j == null) {
            findViewById(R.id.btnSimpan).setEnabled(true);
            Toast.makeText(this, "Pilih siswa, guru, dan jenis bimbingan", Toast.LENGTH_SHORT).show();
            return;
        }
        Db.jalankan(() -> RepositoriBimbingan.simpanBimbingan(s.id(), g.id(), j.id(),
                        tanggal, teks(etTujuan), teks(etCatatan), teks(etHasil), teks(etTindak)),
                new Db.Selesai<Long>() {
                    @Override public void selesai(Long r) { BimbinganFormActivity.this.selesai(R.string.tersimpan); }
                    @Override public void gagal(Exception e) {
                        findViewById(R.id.btnSimpan).setEnabled(true);
                        Toast.makeText(BimbinganFormActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void selesai(int pesanRes) {
        Toast.makeText(this, pesanRes, Toast.LENGTH_SHORT).show();
        finish();
    }

    private static Siswa cariSiswa(List<Siswa> daftar, String nama) {
        for (Siswa s : daftar) if (s.nama().equals(nama)) return s;
        return null;
    }

    private static Guru cariGuru(List<Guru> daftar, String nama) {
        for (Guru g : daftar) if (g.nama().equals(nama)) return g;
        return null;
    }

    private static JenisBimbingan cariJenis(List<JenisBimbingan> daftar, String nama) {
        for (JenisBimbingan j : daftar) if (j.nama().equals(nama)) return j;
        return null;
    }

    private void perbaruiTanggal() {
        etTanggal.setText(Tanggal.fmt(tanggal));
    }

    private static String teks(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
