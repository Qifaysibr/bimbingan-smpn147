// Server mandiri (tanpa Vercel): node server.js
// Cocok untuk uji lokal atau dijalankan di komputer/server sekolah.
import { createServer } from "node:http";
import { readFile } from "node:fs/promises";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import { buatHandler, sesi, kirim } from "./lib/vote.js";

const folder = dirname(fileURLToPath(import.meta.url));
try {
  const isi = await readFile(join(folder, ".env.local"), "utf8").catch(() => readFile(join(folder, ".env"), "utf8"));
  for (const baris of isi.split(/\r?\n/)) {
    const m = baris.match(/^\s*([A-Z_]+)\s*=\s*(.*)\s*$/);
    if (m && !process.env[m[1]]) process.env[m[1]] = m[2].replace(/^["']|["']$/g, "");
  }
} catch { /* tanpa berkas env: pakai environment variable */ }

const rute = { "/api/sesi": buatHandler(sesi), "/api/kirim": buatHandler(kirim) };
const halaman = await readFile(join(folder, "public", "index.html"));
const vercel = JSON.parse(await readFile(join(folder, "vercel.json"), "utf8"));
const headerAman = vercel.headers[0].headers;

createServer((req, res) => {
  for (const h of headerAman) res.setHeader(h.key, h.value);
  const jalur = new URL(req.url, "http://x").pathname;
  if (rute[jalur]) return rute[jalur](req, res);
  if (jalur === "/" || jalur === "/index.html") {
    res.setHeader("Content-Type", "text/html; charset=utf-8");
    return res.end(halaman);
  }
  res.statusCode = 404;
  res.end("Tidak ditemukan");
}).listen(Number(process.env.PORT || 3000), () => {
  console.log(`Web vote berjalan di http://localhost:${process.env.PORT || 3000}`);
});
