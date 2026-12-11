-- =====================================================================
-- PERINGATAN — JANGAN DIJALANKAN DI DB PRODUKSI
-- Skema ALTERNATIF untuk aplikasi mobile (PK bigint + kolom role langsung).
-- Skema KANONIK ada di ../../sql/01_schema.sql (PK uuid + tb_user) dan
-- dipakai aplikasi desktop yang sudah berjalan. Kode mobile belum
-- disesuaikan ke skema kanonik; jangan timpa sql/01_schema.sql dengannya.
-- =====================================================================
-- Bimbingan SMPN 147 — skema PostgreSQL (Neon)
-- =====================================================================

create extension if not exists pgcrypto;

-- Enum ---------------------------------------------------------------
do $$ begin
    create type public.jenis_kelamin as enum ('L', 'P');
exception when duplicate_object then null; end $$;

do $$ begin
    create type public.status_siswa as enum ('AKTIF', 'LULUS', 'PINDAH');
exception when duplicate_object then null; end $$;

do $$ begin
    create type public.semester as enum ('GANJIL', 'GENAP');
exception when duplicate_object then null; end $$;

do $$ begin
    create type public.status_bimbingan as enum ('TERJADWAL', 'SELESAI', 'DIBATALKAN');
exception when duplicate_object then null; end $$;

do $$ begin
    create type public.kategori_perilaku as enum ('POSITIF', 'PERHATIAN', 'PELANGGARAN');
exception when duplicate_object then null; end $$;

do $$ begin
    create type public.role_akun as enum ('ADMIN', 'GURU_BK', 'WALI_KELAS');
exception when duplicate_object then null; end $$;

-- Guru ---------------------------------------------------------------
create table if not exists public.tb_guru (
    id_guru      bigint generated always as identity primary key,
    nip          varchar(30) unique,
    nama         varchar(120) not null,
    jenis_kelamin public.jenis_kelamin not null,
    telepon      varchar(20),
    alamat       text,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now()
);

-- Akun ---------------------------------------------------------------
create table if not exists public.tb_akun (
    id_akun       bigint generated always as identity primary key,
    email         varchar(150) not null unique,
    password_hash text not null,                       -- crypt(plain, gen_salt('bf'))
    id_guru       bigint references public.tb_guru(id_guru) on delete set null,
    role          public.role_akun not null default 'WALI_KELAS',
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now()
);

-- Siswa --------------------------------------------------------------
create table if not exists public.tb_siswa (
    id_siswa      bigint generated always as identity primary key,
    nis           varchar(20) not null unique,
    nisn          varchar(20) unique,
    nama          varchar(120) not null,
    jenis_kelamin public.jenis_kelamin not null,
    tempat_lahir  varchar(100),
    tanggal_lahir date,
    alamat        text,
    no_telepon    varchar(20),
    status        public.status_siswa not null default 'AKTIF',
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now()
);

create index if not exists idx_siswa_nama on public.tb_siswa (nama);

-- Kelas --------------------------------------------------------------
create table if not exists public.tb_kelas (
    id_kelas   bigint generated always as identity primary key,
    kode_kelas varchar(20) not null unique,          -- mis. '7A', '8B'
    nama_kelas varchar(60) not null,
    tingkat    smallint not null check (tingkat between 7 and 9),
    id_wali    bigint references public.tb_guru(id_guru) on delete set null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Tahun ajaran -------------------------------------------------------
create table if not exists public.tb_tahun_ajaran (
    id_tahun_ajaran bigint generated always as identity primary key,
    tahun_mulai     smallint not null,
    tahun_selesai   smallint not null,
    semester        public.semester not null,
    status_aktif    boolean not null default false,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    constraint ck_tahun_ajaran check (tahun_selesai = tahun_mulai + 1),
    constraint uq_tahun_semester unique (tahun_mulai, tahun_selesai, semester)
);

-- Hanya satu tahun ajaran aktif pada satu waktu.
create unique index if not exists uq_tahun_ajaran_aktif
    on public.tb_tahun_ajaran (status_aktif) where status_aktif;

-- Kelas–tahun ajaran (rombongan belajar per semester) ----------------
create table if not exists public.tb_kelas_ajaran (
    id_kelas_ajaran bigint generated always as identity primary key,
    id_kelas        bigint not null references public.tb_kelas(id_kelas) on delete cascade,
    id_tahun_ajaran bigint not null references public.tb_tahun_ajaran(id_tahun_ajaran) on delete cascade,
    id_wali         bigint references public.tb_guru(id_guru) on delete set null,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    constraint uq_kelas_ajaran unique (id_kelas, id_tahun_ajaran)
);

-- Penempatan siswa ---------------------------------------------------
create table if not exists public.tb_siswa_kelas (
    id_siswa_kelas  bigint generated always as identity primary key,
    id_siswa        bigint not null references public.tb_siswa(id_siswa) on delete cascade,
    id_kelas_ajaran bigint not null references public.tb_kelas_ajaran(id_kelas_ajaran) on delete cascade,
    tanggal_masuk   date not null default current_date,
    status          public.status_siswa not null default 'AKTIF',
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    constraint uq_siswa_kelas unique (id_siswa, id_kelas_ajaran)
);

-- Jenis bimbingan ----------------------------------------------------
create table if not exists public.tb_jenis_bimbingan (
    id_jenis_bimbingan bigint generated always as identity primary key,
    nama               varchar(60) not null unique,   -- pribadi/sosial/belajar/karier
    deskripsi          text,
    created_at         timestamptz not null default now()
);

insert into public.tb_jenis_bimbingan (nama, deskripsi) values
    ('Pribadi',   'Bimbingan pribadi siswa'),
    ('Sosial',    'Bimbingan interaksi sosial'),
    ('Belajar',   'Bimbingan studi & cara belajar'),
    ('Karier',    'Bimbingan lanjut studi & karier')
on conflict (nama) do nothing;

-- Bimbingan ----------------------------------------------------------
create table if not exists public.tb_bimbingan (
    id_bimbingan       bigint generated always as identity primary key,
    id_siswa           bigint not null references public.tb_siswa(id_siswa) on delete cascade,
    id_guru            bigint not null references public.tb_guru(id_guru) on delete restrict,
    id_jenis_bimbingan bigint not null references public.tb_jenis_bimbingan(id_jenis_bimbingan) on delete restrict,
    tanggal            date not null default current_date,
    tujuan             text,
    catatan            text,
    hasil              text,
    tindak_lanjut      text,
    status             public.status_bimbingan not null default 'SELESAI',
    created_at         timestamptz not null default now(),
    updated_at         timestamptz not null default now()
);

create index if not exists idx_bimbingan_siswa on public.tb_bimbingan (id_siswa, tanggal desc);
create index if not exists idx_bimbingan_guru  on public.tb_bimbingan (id_guru, tanggal desc);

-- Status perilaku (master) -------------------------------------------
create table if not exists public.tb_status_perilaku (
    id_status bigint generated always as identity primary key,
    kode      varchar(20) not null unique,
    nama      varchar(60) not null,
    kategori  public.kategori_perilaku not null,
    poin      smallint not null default 0
);

insert into public.tb_status_perilaku (kode, nama, kategori, poin) values
    ('P01', 'Datang tepat waktu',        'POSITIF',      5),
    ('P02', 'Aktif membantu teman',      'POSITIF',      5),
    ('A01', 'Terlambat masuk kelas',     'PERHATIAN',   -2),
    ('A02', 'Tidak mengerjakan tugas',   'PERHATIAN',   -3),
    ('B01', 'Berkelahi dengan teman',    'PELANGGARAN', -10),
    ('B02', 'Membolos',                  'PELANGGARAN', -10)
on conflict (kode) do nothing;

-- Catatan perilaku ---------------------------------------------------
create table if not exists public.tb_catatan_perilaku (
    id_catatan      bigint generated always as identity primary key,
    id_siswa        bigint not null references public.tb_siswa(id_siswa) on delete cascade,
    id_guru         bigint not null references public.tb_guru(id_guru) on delete restrict,
    id_status       bigint not null references public.tb_status_perilaku(id_status) on delete restrict,
    tanggal_kejadian date not null default current_date,
    deskripsi       text not null,
    tindak_lanjut   text,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now()
);

create index if not exists idx_catatan_siswa on public.tb_catatan_perilaku (id_siswa, tanggal_kejadian desc);

-- Trigger updated_at -------------------------------------------------
create or replace function public.fn_set_updated_at() returns trigger
language plpgsql as $$
begin
    new.updated_at = now();
    return new;
end $$;

do $$
declare t text;
begin
    foreach t in array array[
        'tb_guru','tb_akun','tb_siswa','tb_kelas','tb_tahun_ajaran',
        'tb_kelas_ajaran','tb_siswa_kelas','tb_bimbingan','tb_catatan_perilaku'
    ] loop
        execute format('drop trigger if exists trg_%s_updated on public.%I', t, t);
        execute format(
            'create trigger trg_%s_updated before update on public.%I
             for each row execute function public.fn_set_updated_at()', t, t);
    end loop;
end $$;
