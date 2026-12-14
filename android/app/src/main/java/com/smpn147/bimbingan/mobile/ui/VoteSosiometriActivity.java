package com.smpn147.bimbingan.mobile.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.RepositoriSosiometri;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Input vote sosiometri untuk satu kegiatan: pilih siswa pemilih, centang
 * teman yang dipilih (dibatasi maksimal_pilihan), lalu simpan.
 *
 * Menyimpan ulang untuk pemilih yang sama akan mengganti pilihan lama
 * (lihat {@link RepositoriSosiometri#simpanVote}).
 */
public class VoteSosiometriActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "extra_id";
    private static final String EXTRA_NAMA = "extra_nama";

    private long idKegiatan;
    private RepositoriSosiometri.Pertanyaan pertanyaan;
    private List<RepositoriSosiometri.Peserta> peserta = new ArrayList<>();
    private RepositoriSosiometri.Peserta pemilih;

    /** Checkbox per id siswa, urut sesuai daftar peserta. */
    private final Map<Long, CheckBox> kotak = new LinkedHashMap<>();
    /** Penjaga agar menerapkan pilihan lama tidak dianggap aksi pengguna. */
    private boolean sedangMuat = false;

    /** Batas baris vote yang digambar sekaligus agar layar tetap ringan. */
    private static final int MAKS_BARIS_VOTE = 60;

    private MaterialAutoCompleteTextView actPemilih;
    private TextView tvPertanyaan, tvJumlah, tvVoteJudul;
    private LinearLayout daftarTeman, daftarVote;
    private Button btnSimpan, btnKosongkan;

    public static void mulai(Context c, long idSosiometri, String nama) {
        Intent i = new Intent(c, VoteSosiometriActivity.class);
        i.putExtra(EXTRA_ID, idSosiometri);
        i.putExtra(EXTRA_NAMA, nama);
        c.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vote_sosiometri);

        idKegiatan = getIntent().getLongExtra(EXTRA_ID, 0);
        String nama = getIntent().getStringExtra(EXTRA_NAMA);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.vote_sosiometri);
        toolbar.setSubtitle(nama == null ? null : nama);
        toolbar.setNavigationOnClickListener(v -> finish());

        actPemilih = findViewById(R.id.actPemilih);
        tvPertanyaan = findViewById(R.id.tvPertanyaan);
        tvJumlah = findViewById(R.id.tvJumlah);
        daftarTeman = findViewById(R.id.daftarTeman);
        daftarVote = findViewById(R.id.daftarVote);
        tvVoteJudul = findViewById(R.id.tvVoteJudul);
        btnSimpan = findViewById(R.id.btnSimpan);
        btnKosongkan = findViewById(R.id.btnKosongkan);

        btnSimpan.setOnClickListener(v -> simpan());
        btnKosongkan.setOnClickListener(v -> kosongkan());
        tombolAktif(false);
        perbaruiJumlah(0);

        muat();
        muatVote();
    }

    // ---------- Muat data -------------------------------------------------

    private void muat() {
        Db.jalankan(() -> new Object[]{
                        RepositoriSosiometri.pertanyaan(idKegiatan),
                        RepositoriSosiometri.peserta(idKegiatan)},
                new Db.Selesai<Object[]>() {
                    @Override
                    public void selesai(Object[] r) {
                        if (isFinishing()) return;
                        pertanyaan = (RepositoriSosiometri.Pertanyaan) r[0];
                        @SuppressWarnings("unchecked")
                        List<RepositoriSosiometri.Peserta> daftar =
                                (List<RepositoriSosiometri.Peserta>) r[1];
                        peserta = daftar;

                        if (pertanyaan != null) {
                            tvPertanyaan.setText(pertanyaan.pertanyaan() + "\n"
                                    + getString(R.string.vote_maksimal, pertanyaan.maksimal()));
                        }
                        isiPemilih();
                    }

                    @Override
                    public void gagal(Exception e) {
                        if (isFinishing()) return;
                        Toast.makeText(VoteSosiometriActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void isiPemilih() {
        String[] nama = new String[peserta.size()];
        for (int i = 0; i < peserta.size(); i++) nama[i] = peserta.get(i).nama();
        actPemilih.setSimpleItems(nama);
        actPemilih.setOnItemClickListener((parent, view, pos, idBaris) -> pilihPemilih(pos));
        if (nama.length == 0) {
            tvJumlah.setText(R.string.kosong);
            Toast.makeText(this, R.string.kosong, Toast.LENGTH_SHORT).show();
        }
    }

    private void pilihPemilih(int posisi) {
        if (posisi < 0 || posisi >= peserta.size()) return;
        pemilih = peserta.get(posisi);
        buatDaftarTeman();
        tombolAktif(false);

        RepositoriSosiometri.Peserta dipilihSekarang = pemilih;
        Db.jalankan(() -> RepositoriSosiometri.pilihanPemilih(idKegiatan, dipilihSekarang.id()),
                new Db.Selesai<List<Long>>() {
                    @Override
                    public void selesai(List<Long> terpilih) {
                        if (isFinishing()) return;
                        // Abaikan bila pemilih sudah diganti sebelum data kembali.
                        if (pemilih != dipilihSekarang) return;
                        terapkanPilihan(terpilih);
                        tombolAktif(pertanyaan != null);
                    }

                    @Override
                    public void gagal(Exception e) {
                        if (isFinishing()) return;
                        Toast.makeText(VoteSosiometriActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ---------- Vote yang sudah tercatat ---------------------------------

    private void muatVote() {
        Db.jalankan(() -> RepositoriSosiometri.vote(idKegiatan),
                new Db.Selesai<List<RepositoriSosiometri.VoteTercatat>>() {
                    @Override
                    public void selesai(List<RepositoriSosiometri.VoteTercatat> daftar) {
                        if (isFinishing()) return;
                        tampilkanVote(daftar);
                    }

                    @Override
                    public void gagal(Exception e) {
                        if (isFinishing()) return;
                        Toast.makeText(VoteSosiometriActivity.this,
                                getString(R.string.muat_gagal, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void tampilkanVote(List<RepositoriSosiometri.VoteTercatat> daftar) {
        daftarVote.removeAllViews();

        java.util.Set<Long> pemilihUnik = new java.util.LinkedHashSet<>();
        for (RepositoriSosiometri.VoteTercatat v : daftar) pemilihUnik.add(v.idPemilih());
        tvVoteJudul.setText(getString(R.string.vote_riwayat, pemilihUnik.size()));

        if (daftar.isEmpty()) {
            TextView kosong = new TextView(this);
            kosong.setText(R.string.vote_riwayat_kosong);
            daftarVote.addView(kosong);
            return;
        }

        int tampil = Math.min(daftar.size(), MAKS_BARIS_VOTE);
        for (int i = 0; i < tampil; i++) daftarVote.addView(barisVote(daftar.get(i)));
        if (daftar.size() > tampil) {
            TextView sisa = new TextView(this);
            sisa.setText(getString(R.string.vote_lainnya, daftar.size() - tampil));
            daftarVote.addView(sisa);
        }
    }

    private View barisVote(RepositoriSosiometri.VoteTercatat v) {
        LinearLayout baris = new LinearLayout(this);
        baris.setOrientation(LinearLayout.HORIZONTAL);
        baris.setGravity(Gravity.CENTER_VERTICAL);

        TextView isi = new TextView(this);
        isi.setText(v.pemilih() + " → " + v.dipilih());
        isi.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        baris.addView(isi);

        Button hapus = new Button(this);
        hapus.setText(R.string.hapus);
        hapus.setOnClickListener(x -> hapusVote(v));
        baris.addView(hapus);
        return baris;
    }

    private void hapusVote(RepositoriSosiometri.VoteTercatat v) {
        long idPilihan = v.idPilihan();
        Db.jalankan(() -> RepositoriSosiometri.hapusVote(idPilihan),
                new Db.Selesai<Integer>() {
                    @Override
                    public void selesai(Integer jumlah) {
                        if (isFinishing()) return;
                        // Bila baris ini milik pemilih yang sedang dibuka, lepas centangnya.
                        if (pemilih != null && pemilih.id() == v.idPemilih()) {
                            CheckBox cb = kotak.get(v.idDipilih());
                            if (cb != null) {
                                sedangMuat = true;
                                cb.setChecked(false);
                                sedangMuat = false;
                                perbaruiJumlah(jumlahTercentang());
                            }
                        }
                        Toast.makeText(VoteSosiometriActivity.this,
                                getString(R.string.vote_terhapus), Toast.LENGTH_SHORT).show();
                        muatVote();
                    }

                    @Override
                    public void gagal(Exception e) {
                        if (isFinishing()) return;
                        Toast.makeText(VoteSosiometriActivity.this,
                                getString(R.string.simpan_gagal, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ---------- Daftar centang -------------------------------------------

    private void buatDaftarTeman() {
        daftarTeman.removeAllViews();
        kotak.clear();
        sedangMuat = true;
        for (RepositoriSosiometri.Peserta p : peserta) {
            if (pemilih != null && p.id() == pemilih.id()) continue; // tak boleh memilih diri sendiri
            CheckBox cb = new CheckBox(this);
            cb.setText(p.nama());
            cb.setOnCheckedChangeListener((v, dicentang) -> {
                if (sedangMuat) return;
                int maks = pertanyaan == null ? 0 : pertanyaan.maksimal();
                if (dicentang && maks > 0 && jumlahTercentang() > maks) {
                    sedangMuat = true;
                    cb.setChecked(false);
                    sedangMuat = false;
                    Toast.makeText(VoteSosiometriActivity.this,
                            getString(R.string.vote_maksimal, maks), Toast.LENGTH_SHORT).show();
                    return;
                }
                perbaruiJumlah(jumlahTercentang());
            });
            daftarTeman.addView(cb);
            kotak.put(p.id(), cb);
        }
        sedangMuat = false;
        perbaruiJumlah(0);
    }

    private void terapkanPilihan(List<Long> terpilih) {
        sedangMuat = true;
        for (Long idSiswa : terpilih) {
            CheckBox cb = kotak.get(idSiswa);
            if (cb != null) cb.setChecked(true);
        }
        sedangMuat = false;
        perbaruiJumlah(jumlahTercentang());
    }

    private int jumlahTercentang() {
        int n = 0;
        for (CheckBox cb : kotak.values()) if (cb.isChecked()) n++;
        return n;
    }

    private void perbaruiJumlah(int tercentang) {
        int maks = pertanyaan == null ? 0 : pertanyaan.maksimal();
        tvJumlah.setText(getString(R.string.vote_terpilih, tercentang, maks));
    }

    private List<Long> dipilihSekarang() {
        List<Long> hasil = new ArrayList<>();
        for (Map.Entry<Long, CheckBox> e : kotak.entrySet()) {
            if (e.getValue().isChecked()) hasil.add(e.getKey());
        }
        return hasil;
    }

    private void tombolAktif(boolean aktif) {
        btnSimpan.setEnabled(aktif);
        btnKosongkan.setEnabled(aktif && pemilih != null);
    }

    // ---------- Aksi ------------------------------------------------------

    private void simpan() {
        if (pertanyaan == null) {
            toast(R.string.vote_belum_ada_pertanyaan);
            return;
        }
        if (pemilih == null) {
            toast(R.string.vote_pilih_pemilih);
            return;
        }
        List<Long> dipilih = dipilihSekarang();
        if (dipilih.isEmpty()) {
            toast(R.string.vote_pilih_minimal);
            return;
        }

        long idPertanyaan = pertanyaan.id();
        long idSiswa = pemilih.id();
        tombolAktif(false);
        Db.jalankan(() -> {
            RepositoriSosiometri.simpanVote(idPertanyaan, idSiswa, dipilih, null);
            return dipilih.size();
        }, new Db.Selesai<Integer>() {
            @Override
            public void selesai(Integer jumlah) {
                if (isFinishing()) return;
                tombolAktif(true);
                Toast.makeText(VoteSosiometriActivity.this,
                        getString(R.string.vote_tersimpan), Toast.LENGTH_SHORT).show();
                muatVote();
            }

            @Override
            public void gagal(Exception e) {
                if (isFinishing()) return;
                tombolAktif(true);
                Toast.makeText(VoteSosiometriActivity.this,
                        getString(R.string.simpan_gagal, e.getMessage()),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void kosongkan() {
        if (pemilih == null) {
            toast(R.string.vote_pilih_pemilih);
            return;
        }
        long idSiswa = pemilih.id();
        tombolAktif(false);
        Db.jalankan(() -> RepositoriSosiometri.hapusVoteSiswa(idKegiatan, idSiswa),
                new Db.Selesai<Integer>() {
                    @Override
                    public void selesai(Integer jumlah) {
                        if (isFinishing()) return;
                        sedangMuat = true;
                        for (CheckBox cb : kotak.values()) cb.setChecked(false);
                        sedangMuat = false;
                        perbaruiJumlah(0);
                        tombolAktif(true);
                        Toast.makeText(VoteSosiometriActivity.this,
                                getString(R.string.vote_terhapus), Toast.LENGTH_SHORT).show();
                        muatVote();
                    }

                    @Override
                    public void gagal(Exception e) {
                        if (isFinishing()) return;
                        tombolAktif(true);
                        Toast.makeText(VoteSosiometriActivity.this,
                                getString(R.string.simpan_gagal, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void toast(int pesan) {
        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show();
    }
}
