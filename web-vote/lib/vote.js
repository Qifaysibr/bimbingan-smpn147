// Logika server web vote. Semua aturan (kode valid, kegiatan berlangsung,
// teman sekelas, batas pilihan, sekali isi) diperiksa di database oleh
// fungsi public.vote_sesi dan public.vote_kirim (sql/05_vote_web.sql).
// Di sini hanya ada pemeriksaan bentuk data supaya permintaan aneh ditolak cepat.

let kueri;

async function siapkanKueri() {
  if (kueri) return kueri;
  // Bersihkan nilai env: PowerShell sering menambahkan BOM/CRLF saat nilai
  // dikirim lewat pipa, dan sebagian orang menempelkannya beserta tanda kutip.
  const url = (process.env.VOTE_DATABASE_URL || "")
    .replace(/^\uFEFF/, "")
    .trim()
    .replace(/^["']|["']$/g, "");
  if (!url) throw new Error("VOTE_DATABASE_URL belum diatur di Environment Variables");
  if (!/^postgres(ql)?:\/\//.test(url)) {
    throw new Error("VOTE_DATABASE_URL tidak diawali postgresql:// (periksa nilai yang ditempel)");
  }

  if (process.env.VOTE_DB_DRIVER === "pg") {
    // Untuk server sendiri / uji lokal dengan Postgres biasa.
    const { default: pg } = await import("pg");
    const pool = new pg.Pool({ connectionString: url, max: 5 });
    kueri = async (sql, params) => (await pool.query(sql, params)).rows;
  } else {
    // Bawaan: driver HTTP Neon, cocok untuk Vercel/Netlify (serverless).
    const { neon } = await import("@neondatabase/serverless");
    const sql = neon(url);
    kueri = (teks, params) => sql.query(teks, params);
  }
  return kueri;
}

function bacaKode(nilai) {
  if (typeof nilai !== "string") return null;
  const kode = nilai.replace(/[^A-Za-z0-9]/g, "").toUpperCase();
  return kode.length === 8 ? kode : null;
}

/** POST /api/sesi  body: {kode} */
export async function sesi(body) {
  const kode = bacaKode(body?.kode);
  if (!kode) return { kode: 200, data: { status: "KODE_SALAH" } };
  const q = await siapkanKueri();
  const baris = await q("select public.vote_sesi($1) as hasil", [kode]);
  return { kode: 200, data: baris[0].hasil };
}

/** POST /api/kirim  body: {kode, jawaban:[{pertanyaan, pilihan:[{id, alasan}]}]} */
export async function kirim(body) {
  const kode = bacaKode(body?.kode);
  if (!kode) return { kode: 200, data: { status: "KODE_SALAH" } };

  const tidakValid = { kode: 400, data: { status: "TIDAK_VALID", pesan: "Data pilihan tidak valid." } };
  const jawaban = body?.jawaban;
  if (!Array.isArray(jawaban) || jawaban.length === 0 || jawaban.length > 50) return tidakValid;
  const bersih = [];
  for (const j of jawaban) {
    if (!Number.isSafeInteger(j?.pertanyaan) || j.pertanyaan <= 0) return tidakValid;
    if (!Array.isArray(j.pilihan) || j.pilihan.length > 20) return tidakValid;
    const pilihan = [];
    for (const p of j.pilihan) {
      if (!Number.isSafeInteger(p?.id) || p.id <= 0) return tidakValid;
      const alasan = typeof p.alasan === "string" ? p.alasan.trim().slice(0, 300) : "";
      pilihan.push({ id: p.id, alasan });
    }
    bersih.push({ pertanyaan: j.pertanyaan, pilihan });
  }

  const q = await siapkanKueri();
  const baris = await q(
    "select public.vote_kirim($1, $2::jsonb) as hasil",
    [kode, JSON.stringify(bersih)]
  );
  return { kode: 200, data: baris[0].hasil };
}

/** Pembungkus handler gaya Vercel/Node: (req, res). */
export function buatHandler(fungsi) {
  return async function handler(req, res) {
    res.setHeader("Cache-Control", "no-store");
    res.setHeader("X-Content-Type-Options", "nosniff");
    if (req.method !== "POST") {
      res.statusCode = 405;
      res.setHeader("Allow", "POST");
      res.end();
      return;
    }
    try {
      let body = req.body;
      if (body === undefined) body = await bacaBody(req);
      if (typeof body === "string") {
        try {
          body = JSON.parse(body || "{}");
        } catch {
          res.statusCode = 400;
          res.setHeader("Content-Type", "application/json; charset=utf-8");
          res.end(JSON.stringify({ status: "TIDAK_VALID", pesan: "Permintaan tidak valid." }));
          return;
        }
      }
      const hasil = await fungsi(body);
      res.statusCode = hasil.kode;
      res.setHeader("Content-Type", "application/json; charset=utf-8");
      res.end(JSON.stringify(hasil.data));
    } catch (e) {
      console.error("[vote]", e?.message || e);
      res.statusCode = 500;
      res.setHeader("Content-Type", "application/json; charset=utf-8");
      res.end(JSON.stringify({ status: "GALAT", pesan: "Server sedang bermasalah. Coba lagi sebentar." }));
    }
  };
}

function bacaBody(req) {
  return new Promise((resolve, reject) => {
    let isi = "";
    req.on("data", (c) => {
      isi += c;
      if (isi.length > 10_000) {
        reject(new Error("body terlalu besar"));
        req.destroy();
      }
    });
    req.on("end", () => resolve(isi));
    req.on("error", reject);
  });
}
