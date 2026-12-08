package com.smpn147.bimbingan.dao;

import com.smpn147.bimbingan.db.Db;
import com.smpn147.bimbingan.model.Models.Guru;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** CRUD data guru / pegawai. */
public final class GuruDao {

    private GuruDao() {
    }

    public static List<Guru> cari(String kataKunci) {
        String kunci = kataKunci == null ? "" : kataKunci.trim();
        List<Guru> list = new ArrayList<>();
        for (Map<String, Object> r : Db.maps("""
                select id_guru, coalesce(nip,'-') as nip, nama_guru, jenis_kelamin::text as jk,
                       coalesce(no_telepon,'-') as telepon, coalesce(jabatan,'-') as jabatan,
                       status_guru::text as status
                  from public.tb_guru
                 where ? = '' or nama_guru ilike ? or coalesce(nip,'') ilike ?
                 order by nama_guru
                """, kunci, "%" + kunci + "%", "%" + kunci + "%")) {
            list.add(petakan(r));
        }
        return list;
    }

    public static List<Guru> semua() {
        return cari("");
    }

    public static Guru byId(long id) {
        List<Map<String, Object>> hasil = Db.maps("""
                select id_guru, coalesce(nip,'-') as nip, nama_guru, jenis_kelamin::text as jk,
                       coalesce(no_telepon,'-') as telepon, coalesce(jabatan,'-') as jabatan,
                       status_guru::text as status
                  from public.tb_guru where id_guru = ?
                """, id);
        return hasil.isEmpty() ? null : petakan(hasil.get(0));
    }

    public static long simpan(String nip, String nama, String jenisKelamin, String telepon,
                              String jabatan, String status) {
        return Db.insert("""
                insert into public.tb_guru (nip, nama_guru, jenis_kelamin, no_telepon, jabatan, status_guru)
                values (?, ?, ?::public.jenis_kelamin, ?, ?, ?::public.status_guru)
                returning id_guru
                """, kosongJadiNull(nip), nama, jenisKelamin, kosongJadiNull(telepon),
                kosongJadiNull(jabatan), status);
    }

    public static void ubah(long id, String nip, String nama, String jenisKelamin, String telepon,
                            String jabatan, String status) {
        Db.exec("""
                update public.tb_guru
                   set nip = ?, nama_guru = ?, jenis_kelamin = ?::public.jenis_kelamin,
                       no_telepon = ?, jabatan = ?, status_guru = ?::public.status_guru
                 where id_guru = ?
                """, kosongJadiNull(nip), nama, jenisKelamin, kosongJadiNull(telepon),
                kosongJadiNull(jabatan), status, id);
    }

    public static void hapus(long id) {
        Db.exec("delete from public.tb_guru where id_guru = ?", id);
    }

    public static long jumlah() {
        return Db.count("select count(*) from public.tb_guru where status_guru = 'AKTIF'");
    }

    private static Guru petakan(Map<String, Object> r) {
        return new Guru(
                ReferensiDao.angka(r.get("id_guru")),
                (String) r.get("nip"),
                (String) r.get("nama_guru"),
                r.get("jk") == null ? "L" : (String) r.get("jk"),
                (String) r.get("telepon"),
                (String) r.get("jabatan"),
                (String) r.get("status"));
    }

    static String kosongJadiNull(String nilai) {
        return nilai == null || nilai.isBlank() ? null : nilai.trim();
    }
}
