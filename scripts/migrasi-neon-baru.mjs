// Migrasi skema ke project Neon yang baru (database kosong) + akun admin pertama
// + akun database khusus web vote. Dipanggil oleh setup-neon-baru.bat setelah
// `neon init` menulis kredensial ke .env.local / .env.
//
// Tidak pernah menampilkan connection string atau kata sandi.
import { readFile, writeFile } from "node:fs/promises";
import { existsSync } from "node:fs";
import { randomBytes } from "node:crypto";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import readline from "node:readline";
import pg from "pg";

const akar = join(dirname(fileURLToPath(import.meta.url)), "..");

async function bacaEnv() {
  const env = {};
  for (const nama of [".env", ".env.local"]) {          // .env.local menang
    const p = join(akar, nama);
    if (!existsSync(p)) continue;
    for (const baris of (await readFile(p, "utf8")).split(/\r?\n/)) {
      const m = baris.match(/^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)\s*$/);
      if (m) env[m[1]] = m[2].replace(/^["']|["']$/g, "");
    }
  }
  return env;
}

function tanya(soal, { rahasia = false } = {}) {
  return new Promise((resolve) => {
    const rl = readline.createInterface({ input: process.stdin, output: process.stdout, terminal: true });
    if (rahasia) {
      rl._writeToOutput = (s) => {
        if (s.startsWith(soal)) rl.output.write(soal);
        else rl.output.write(s.includes("\n") || s.includes("\r") ? "\n" : "*");
      };
    }
    rl.question(soal, (jawab) => { rl.close(); if (rahasia) process.stdout.write("\n"); resolve(jawab.trim()); });
  });
}

function ok(t) { console.log("  [OK] " + t); }
function info(t) { console.log("  [..] " + t); }

const env = await bacaEnv();
let url = env.DATABASE_URL_UNPOOLED || process.env.DATABASE_URL_UNPOOLED;
if (!url && (env.DATABASE_URL || process.env.DATABASE_URL)) {
  // Migrasi sebaiknya lewat endpoint direct: buang "-pooler" dari host.
  url = (env.DATABASE_URL || process.env.DATABASE_URL).replace("-pooler.", ".");
}
if (!url) {
  console.error("DATABASE_URL tidak ditemukan di .env.local/.env. Jalankan `neon init` dulu.");
  process.exit(1);
}

const lokal = /@(localhost|127\.0\.0\.1)[:/]/.test(url);
const db = new pg.Client({ connectionString: url, ssl: lokal ? false : { rejectUnauthorized: true } });
await db.connect();
const host = new URL(url).hostname;
info("Terhubung ke " + host.replace(/^([^.]+)\..*$/, "$1") + " ...");

// 1. Skema (dilewati bila tabel sudah ada, supaya aman dijalankan ulang)
const sudahAda = (await db.query("select to_regclass('public.tb_siswa') is not null as ada")).rows[0].ada;
if (sudahAda) {
  ok("Skema sudah ada, sql/01_schema.sql dilewati");
} else {
  await db.query(await readFile(join(akar, "sql", "01_schema.sql"), "utf8"));
  ok("sql/01_schema.sql (18 tabel, trigger, view)");
}
for (const f of ["04_sosiometri_vote.sql", "05_vote_web.sql", "06_sosiometri_suka_tidak.sql", "07_sosiometri_banyak_pertanyaan.sql"]) {
  await db.query(await readFile(join(akar, "sql", f), "utf8"));
  ok("sql/" + f);
}

// 2. Akun admin pertama (database kosong tidak punya akun untuk login)
const jumlahAkun = Number((await db.query("select count(*) from public.tb_akun")).rows[0].count);
if (jumlahAkun > 0) {
  ok("Akun login sudah ada (" + jumlahAkun + "), pembuatan admin dilewati");
} else {
  console.log("\n  Buat akun ADMIN pertama untuk login ke aplikasi BK:");
  const nama = (await tanya("    Nama lengkap : ")) || "Administrator";
  let email = "";
  while (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) email = await tanya("    Email        : ");
  let sandi = "";
  while (sandi.length < 8) {
    sandi = await tanya("    Kata sandi (min. 8 karakter): ", { rahasia: true });
    if (sandi.length < 8) { console.log("    Terlalu pendek."); continue; }
    const ulang = await tanya("    Ulangi kata sandi           : ", { rahasia: true });
    if (ulang !== sandi) { console.log("    Tidak sama, ulangi."); sandi = ""; }
  }
  await db.query("begin");
  try {
    const guru = await db.query(
      "insert into public.tb_guru (nama_guru, jabatan) values ($1, 'Administrator') returning id_guru", [nama]);
    const akun = await db.query(
      "insert into public.tb_akun (email, password_hash, nama_lengkap) values ($1, crypt($2, gen_salt('bf')), $3) returning id_akun",
      [email, sandi, nama]);
    await db.query(
      "insert into public.tb_user (id_akun, id_guru, username, role) values ($1, $2, $3, 'ADMIN')",
      [akun.rows[0].id_akun, guru.rows[0].id_guru, email.split("@")[0]]);
    await db.query("commit");
    ok("Akun ADMIN dibuat untuk " + email);
  } catch (e) {
    await db.query("rollback");
    throw e;
  }
}

// 3. Akun database khusus web vote (sandi acak, disimpan ke web-vote/.env.local)
const berkasVote = join(akar, "web-vote", ".env.local");
if (existsSync(berkasVote) && (await readFile(berkasVote, "utf8")).includes("VOTE_DATABASE_URL=")) {
  ok("web-vote/.env.local sudah ada, sandi vote_web tidak diubah");
} else {
  const sandiVote = randomBytes(24).toString("base64url");
  try {
    await db.query(`alter role vote_web with login password '${sandiVote}'`);
    const pooled = env.DATABASE_URL || url.replace(/^([^@]+@)([^.]+)\./, "$1$2-pooler.");
    const u = new URL(pooled);
    u.username = "vote_web";
    u.password = sandiVote;
    await writeFile(berkasVote,
      "# Dibuat otomatis oleh setup-neon-baru. RAHASIA, jangan di-commit.\n" +
      "# Salin nilai ini ke Environment Variables di Vercel.\n" +
      "VOTE_DATABASE_URL=" + u.toString() + "\n");
    ok("Role vote_web aktif; koneksinya disimpan di web-vote/.env.local");
  } catch (e) {
    console.log("  [!!] Role vote_web belum bisa diaktifkan otomatis: " + e.message);
    console.log("       Lihat web-vote/PANDUAN.md langkah 2.");
  }
}

await db.end();
console.log("\n  Migrasi selesai.");
