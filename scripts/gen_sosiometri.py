#!/usr/bin/env python3
"""Generate sosiometragram SVG dari tabel sosiometri (Neon/Postgres)."""
import os, sys, math
from pathlib import Path
import psycopg2
from collections import Counter

KEGIATAN = sys.argv[1] if len(sys.argv) > 1 else None
OUT = sys.argv[2] if len(sys.argv) > 2 else "docs/sosiometri.svg"

def muat_env():
    """Baca .env.local dari akar repo (jangan timbulkan variabel yang sudah ada)."""
    akar = Path(__file__).resolve().parent.parent
    env = akar / ".env.local"
    if env.exists():
        for baris in env.read_text().splitlines():
            baris = baris.strip()
            if not baris or baris.startswith("#") or "=" not in baris:
                continue
            k, _, v = baris.partition("=")
            os.environ.setdefault(k.strip(), v.strip().strip('"').strip("'"))

muat_env()
url = os.environ.get("DATABASE_URL_UNPOOLED") or os.environ.get("DATABASE_URL") or ""
if not url:
    sys.exit("DATABASE_URL / DATABASE_URL_UNPOOLED tidak ditemukan (.env.local / lingkungan)")
conn = psycopg2.connect(url)
cur = conn.cursor()

if KEGIATAN:
    cur.execute("select id_sosiometri, nama_kegiatan from public.tb_sosiometri where nama_kegiatan ilike %s", (f"%{KEGIATAN}%",))
else:
    cur.execute("select id_sosiometri, nama_kegiatan from public.tb_sosiometri order by tanggal_kegiatan desc, id_sosiometri desc limit 1")
row = cur.fetchone()
if not row:
    sys.exit("Tidak ada kegiatan sosiometri ditemukan")
id_sosiometri, nama_kegiatan = row
print(f"Kegiatan: {nama_kegiatan} (id={id_sosiometri})")

cur.execute("""
    select s.id_siswa, s.nama_siswa,
           left(s.nama_siswa, 1) || substring(split_part(s.nama_siswa,' ',2),1,1) as inisial
      from public.tb_siswa_kelas sk
      join public.tb_siswa s on s.id_siswa = sk.id_siswa
     where sk.id_kelas_ajaran = (select id_kelas_ajaran from public.tb_sosiometri where id_sosiometri = %s)
       and sk.status = 'AKTIF' and s.status_siswa = 'AKTIF'
     order by s.nama_siswa
""", (id_sosiometri,))
siswa = cur.fetchall()
pos = {sid: i for i, (sid, *_) in enumerate(siswa)}
n = len(siswa)
print(f"Siswa aktif: {n}")

cur.execute("""
    select j.id_siswa as id_pemilih, p.id_siswa_dipilih as id_dipilih, count(*) as bobot
      from public.tb_sosiometri_pilihan p
      join public.tb_sosiometri_jawaban j on j.id_jawaban = p.id_jawaban
      join public.tb_sosiometri_pertanyaan q on q.id_pertanyaan = j.id_pertanyaan
     where q.id_sosiometri = %s
       and j.id_siswa <> p.id_siswa_dipilih
     group by 1, 2
     order by 3 desc
""", (id_sosiometri,))
edges = cur.fetchall()
indegree = Counter({s[0]: 0 for s in siswa})
for p, d, b in edges:
    indegree[d] += b

conn.close()

R, CX, CY, NODE_R = 255, 350, 350, 28
coords = {}
for sid, nama, ini in siswa:
    i = pos[sid]
    a = 2 * math.pi * i / n - math.pi / 2
    coords[sid] = (CX + R * math.cos(a), CY + R * math.sin(a))

star = max(indegree, key=indegree.get) if indegree else None
svg = [f'<svg xmlns="http://www.w3.org/2000/svg" width="700" height="700" viewBox="0 0 700 700" font-family="Segoe UI, sans-serif">']
svg.append(f'<text x="350" y="40" text-anchor="middle" font-size="20" font-weight="700" fill="#1e293b">Sosiometri — {nama_kegiatan}</text>')
svg.append(f'<circle cx="{CX}" cy="{CY}" r="{R}" fill="none" stroke="#e2e8f0" stroke-width="1.5" stroke-dasharray="4 4"/>')
svg.append('<defs><marker id="arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="#64748b"/></marker></defs>')

def shorten(x1, y1, x2, y2, pad):
    dx, dy = x2 - x1, y2 - y1
    L = math.hypot(dx, dy) or 1
    return (x1 + dx / L * pad, y1 + dy / L * pad, x2 - dx / L * (pad + 8), y2 - dy / L * (pad + 8))

for p, d, b in edges:
    if p not in coords or d not in coords:
        continue
    x1, y1 = coords[p]; x2, y2 = coords[d]
    ux1, uy1, ux2, uy2 = shorten(x1, y1, x2, y2, NODE_R + 2)
    tebal = min(1 + b, 6)
    warna = "#ef4444" if b >= 3 else ("#f59e0b" if b == 2 else "#94a3b8")
    svg.append(f'<line x1="{ux1:.1f}" y1="{uy1:.1f}" x2="{ux2:.1f}" y2="{uy2:.1f}" stroke="{warna}" stroke-width="{tebal}" marker-end="url(#arr)" opacity="0.85"/>')

for sid, nama, ini in siswa:
    x, y = coords[sid]
    terpilih = indegree.get(sid, 0)
    fill = "#16a34a" if sid == star else ("#0ea5e9" if terpilih > 0 else "#64748b")
    svg.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{NODE_R}" fill="{fill}" stroke="white" stroke-width="3"/>')
    svg.append(f'<text x="{x:.1f}" y="{y + 4:.1f}" text-anchor="middle" font-size="13" font-weight="700" fill="white">{ini}</text>')
    a = 2 * math.pi * pos[sid] / n - math.pi / 2
    lx, ly = CX + (R + 40) * math.cos(a), CY + (R + 40) * math.sin(a)
    svg.append(f'<text x="{lx:.1f}" y="{ly:.1f}" text-anchor="middle" font-size="11" fill="#334155">{nama} ({terpilih})</text>')

nama_star = next((s[1] for s in siswa if s[0] == star), "-")
svg.append(f'<text x="350" y="660" text-anchor="middle" font-size="12" fill="#475569">Angka dalam kurung = pilihan diterima (bintang: {nama_star})</text>')
svg.append('<rect x="215" y="672" width="12" height="12" fill="#94a3b8"/><text x="233" y="682" font-size="11" fill="#475569">1 pilihan</text>')
svg.append('<rect x="305" y="672" width="12" height="12" fill="#f59e0b"/><text x="323" y="682" font-size="11" fill="#475569">2 pilihan</text>')
svg.append('<rect x="395" y="672" width="12" height="12" fill="#ef4444"/><text x="413" y="682" font-size="11" fill="#475569">≥3 pilihan</text>')
svg.append('</svg>')

os.makedirs(os.path.dirname(OUT) or ".", exist_ok=True)
with open(OUT, "w", encoding="utf-8") as f:
    f.write("\n".join(svg))
print(f"SVG ditulis: {OUT} ({len(edges)} edges, bintang: {nama_star} indegree={indegree.get(star, 0)})")
