package com.smpn147.bimbingan.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.Db;
import com.smpn147.bimbingan.mobile.db.Repositori;
import com.smpn147.bimbingan.mobile.model.Models.Akun;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etSandi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Session.masuk(this)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_login);
        etEmail = findViewById(R.id.etEmail);
        etSandi = findViewById(R.id.etSandi);

        findViewById(R.id.btnMasuk).setOnClickListener(v -> masuk());
    }

    private void masuk() {
        String email = teks(etEmail), sandi = teks(etSandi);
        if (email.isEmpty() || sandi.isEmpty()) {
            Toast.makeText(this, "Email dan kata sandi wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        findViewById(R.id.btnMasuk).setEnabled(false);
        Db.jalankan(() -> Repositori.login(email, sandi), new Db.Selesai<Akun>() {
            @Override
            public void selesai(Akun a) {
                findViewById(R.id.btnMasuk).setEnabled(true);
                if (a == null) {
                    Toast.makeText(LoginActivity.this,
                            "Email atau kata sandi salah", Toast.LENGTH_SHORT).show();
                    return;
                }
                Session.simpan(LoginActivity.this, a);
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }

            @Override
            public void gagal(Exception e) {
                findViewById(R.id.btnMasuk).setEnabled(true);
                Toast.makeText(LoginActivity.this,
                        getString(R.string.muat_gagal, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private static String teks(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
