package com.smpn147.bimbingan.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.smpn147.bimbingan.mobile.R;

public class MainActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.masuk(this)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        toolbar = findViewById(R.id.toolbar);

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            Fragment f;
            int id = item.getItemId();
            if (id == R.id.nav_siswa) {
                f = new SiswaFragment();
                judul(R.string.judul_siswa, R.string.sub_siswa);
            } else if (id == R.id.nav_bimbingan) {
                f = new BimbinganFragment();
                judul(R.string.judul_bimbingan, R.string.sub_bimbingan);
            } else if (id == R.id.nav_perilaku) {
                f = new PerilakuFragment();
                judul(R.string.judul_perilaku, R.string.sub_perilaku);
            } else if (id == R.id.nav_kelas) {
                f = new KelasFragment();
                judul(R.string.judul_kelas, R.string.sub_kelas);
            } else {
                f = new DashboardFragment();
                judul(R.string.judul_dashboard, R.string.sub_dashboard);
            }
            getSupportFragmentManager().beginTransaction()
                    .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                    .replace(R.id.container, f)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_dashboard);
        }
    }

    private void judul(int judulRes, int subRes) {
        if (toolbar == null) return;
        toolbar.setTitle(judulRes);
        toolbar.setSubtitle(subRes);
    }
}
