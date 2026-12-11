package com.smpn147.bimbingan.mobile.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.smpn147.bimbingan.mobile.R;
import com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.EdgeSosiometri;
import com.smpn147.bimbingan.mobile.db.RepositoriSosiometri.NodeSosiometri;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Diagram sosiometri gaya Moreno klasik: node siswa di lingkaran,
 * panah pemilih -> dipilih, tebal edge mengikuti jumlah pilihan.
 *
 * Node: hijau = bintang kelas (diterima terbanyak), biru = dipilih,
 * abu = tidak dipilih. Tap node untuk menyorot edge yang terhubung.
 */
public class SosiometriView extends View {

    private static final float RADIUS_LINGKARAN = 0.34f; // dari sisi pendek kanvas
    private static final float RADIUS_NODE = 30f;

    private List<NodeSosiometri> node;
    private List<EdgeSosiometri> edge;
    private final Map<Long, Float[]> posisi = new HashMap<>();
    private long idDisorot = -1;
    private Paint catIsi, catGaris, catTeksNode, catTeksLabel, catLingkaranBantu;

    public SosiometriView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        catIsi = new Paint(Paint.ANTI_ALIAS_FLAG);
        catGaris = new Paint(Paint.ANTI_ALIAS_FLAG);
        catGaris.setStyle(Paint.Style.STROKE);
        catLingkaranBantu = new Paint(Paint.ANTI_ALIAS_FLAG);
        catLingkaranBantu.setStyle(Paint.Style.STROKE);
        catLingkaranBantu.setStrokeWidth(2f);
        catLingkaranBantu.setColor(0x33000000);
        catTeksNode = new Paint(Paint.ANTI_ALIAS_FLAG);
        catTeksNode.setTextAlign(Paint.Align.CENTER);
        catTeksNode.setColor(0xFFFFFFFF);
        catTeksNode.setTextSize(30f);
        catTeksNode.setFakeBoldText(true);
        catTeksLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
        catTeksLabel.setTextAlign(Paint.Align.CENTER);
        catTeksLabel.setColor(0xFF334155);
        catTeksLabel.setTextSize(24f);
    }

    public void setHasil(List<NodeSosiometri> node, List<EdgeSosiometri> edge) {
        this.node = node;
        this.edge = edge;
        this.idDisorot = -1;
        posisiKanvas();
        invalidate();
    }

    /** Hitung posisi node sekali (memakai sisi pendek kanvas agar proporsional). */
    private void posisiKanvas() {
        posisi.clear();
        if (node == null || node.isEmpty()) return;
        int n = node.size();
        int sisi = Math.min(getWidth(), getHeight());
        if (sisi <= 0) return;
        float radius = sisi * RADIUS_LINGKARAN;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        for (int i = 0; i < n; i++) {
            double sudut = 2 * Math.PI * i / n - Math.PI / 2;
            float x = cx + radius * (float) Math.cos(sudut);
            float y = cy + radius * (float) Math.sin(sudut);
            posisi.put(node.get(i).idSiswa(), new Float[]{x, y});
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        posisiKanvas();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (node == null || node.isEmpty() || posisi.isEmpty()) return;

        // Lingkaran bantu
        float sisi = Math.min(getWidth(), getHeight());
        c.drawCircle(getWidth() / 2f, getHeight() / 2f, sisi * RADIUS_LINGKARAN, catLingkaranBantu);

        if (edge != null) {
            for (EdgeSosiometri e : edge) {
                Float[] a = posisi.get(e.idPemilih()), b = posisi.get(e.idDipilih());
                if (a == null || b == null) continue;
                boolean disorot = idDisorot == -1
                        || idDisorot == e.idPemilih() || idDisorot == e.idDipilih();
                gambarPanah(c, a[0], a[1], b[0], b[1], e.bobot(), disorot);
            }
        }

        long maks = 0;
        for (NodeSosiometri n : node) maks = Math.max(maks, n.diterima());

        for (NodeSosiometri n : node) {
            Float[] p = posisi.get(n.idSiswa());
            if (p == null) continue;
            boolean warna;
            if (n.diterima() == maks && maks > 0) warna = true;
            else warna = n.diterima() > 0 ? false : false;
            // hijau: bintang; biru: dipilih; abu: tidak dipilih
            int warnaIsi = (n.diterima() == maks && maks > 0)
                    ? getResources().getColor(R.color.kategori_positif)
                    : (n.diterima() > 0 ? 0xFF0EA5E9 : 0xFF64748B);
            catIsi.setColor(warnaIsi);
            boolean redup = idDisorot != -1
                    && idDisorot != n.idSiswa()
                    && !punyaEdge(n.idSiswa());
            catIsi.setAlpha(redup ? 80 : 255);

            c.drawCircle(p[0], p[1], RADIUS_NODE, catIsi);
            String inisial = inisial(n.nama());
            float baseline = p[1] + (catTeksNode.descent() - catTeksNode.ascent()) / 2f
                    - catTeksNode.descent() / 2f;
            c.drawText(inisial, p[0], baseline, catTeksNode);

            String label = n.nama() + " (" + n.diterima() + ")";
            float dy = p[1] < getHeight() / 2f ? -RADIUS_NODE - 12f : RADIUS_NODE + 32f;
            catTeksLabel.setAlpha(redup ? 100 : 255);
            c.drawText(label, p[0], p[1] + dy, catTeksLabel);
        }
        catIsi.setAlpha(255);
        catTeksLabel.setAlpha(255);
    }

    private boolean punyaEdge(long id) {
        if (edge == null) return false;
        for (EdgeSosiometri e : edge) {
            if (e.idPemilih() == id || e.idDipilih() == id) return true;
        }
        return false;
    }

    /** Panah dengan pendekatan konfigurasi geometri edge dari radius node. */
    private void gambarPanah(Canvas c, float x1, float y1, float x2, float y2,
                             long bobot, boolean tampil) {
        float dx = x2 - x1, dy = y2 - y1;
        float jarak = (float) Math.sqrt(dx * dx + dy * dy);
        if (jarak < 1) return;
        float nx = dx / jarak, ny = dy / jarak;

        float startX = x1 + nx * (RADIUS_NODE + 6f);
        float startY = y1 + ny * (RADIUS_NODE + 6f);
        float endX = x2 - nx * (RADIUS_NODE + 12f);
        float endY = y2 - ny * (RADIUS_NODE + 12f);

        catGaris.setColor(0xFF64748B);
        catGaris.setStrokeWidth(2f + Math.min(bobot, 5f));
        catGaris.setAlpha(tampil ? 200 : 40);
        c.drawLine(startX, startY, endX, endY, catGaris);

        // Kepala panah
        Path kepala = new Path();
        float ukuran = 14f;
        kepala.moveTo(endX, endY);
        kepala.lineTo(endX - nx * ukuran - ny * ukuran * 0.6f,
                      endY - ny * ukuran + nx * ukuran * 0.6f);
        kepala.lineTo(endX - nx * ukuran + ny * ukuran * 0.6f,
                      endY - ny * ukuran - nx * ukuran * 0.6f);
        kepala.close();
        Paint catKepala = new Paint(Paint.ANTI_ALIAS_FLAG);
        catKepala.setColor(0xFF64748B);
        catKepala.setAlpha(tampil ? 200 : 40);
        c.drawPath(kepala, catKepala);
    }

    /** Tap node: sorot; tap area lain: lepas sorot. */
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (ev.getAction() != MotionEvent.ACTION_DOWN) return false;
        long ketemu = -1;
        for (Map.Entry<Long, Float[]> e : posisi.entrySet()) {
            float dx = ev.getX() - e.getValue()[0];
            float dy = ev.getY() - e.getValue()[1];
            if (dx * dx + dy * dy <= (RADIUS_NODE + 20f) * (RADIUS_NODE + 20f)) {
                ketemu = e.getKey();
                break;
            }
        }
        idDisorot = (ketemu == idDisorot) ? -1 : ketemu;
        invalidate();
        return true;
    }

    private static String inisial(String nama) {
        if (nama == null || nama.isBlank()) return "?";
        String[] kata = nama.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        sb.append(Character.toUpperCase(kata[0].charAt(0)));
        if (kata.length > 1) sb.append(Character.toUpperCase(kata[1].charAt(0)));
        return sb.toString();
    }
}
