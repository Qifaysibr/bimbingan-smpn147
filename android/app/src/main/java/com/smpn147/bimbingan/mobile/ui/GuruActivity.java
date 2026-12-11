package com.smpn147.bimbingan.mobile.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.smpn147.bimbingan.mobile.R;

/**
 * Host untuk {@link GuruFragment} — dibuka dari kartu Dashboard
 * (menu bawah tidak punya tab khusus guru).
 */
public class GuruActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guru_host);
        setTitle(R.string.guru);

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.container, new GuruFragment())
                    .commit();
        }
    }
}
