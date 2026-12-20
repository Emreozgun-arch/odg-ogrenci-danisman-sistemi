package com.maltepe.odg.web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/** Sistem içi bildirimler (FR-14) ve erişim/işlem kaydı (NFR-03). */
@Component
public class Olaylar {

    private final JdbcTemplate jdbc;

    public Olaylar(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void bildir(int kullaniciId, String tur, String mesaj) {
        jdbc.update("insert into bildirim(kullanici_id, tur, mesaj) values (?, ?, ?)", kullaniciId, tur, mesaj);
    }

    public void bildir(List<Integer> kullanicilar, String tur, String mesaj) {
        kullanicilar.forEach(k -> bildir(k, tur, mesaj));
    }

    public void denetim(Integer kullaniciId, String islem, String tablo, Integer kayitId) {
        jdbc.update("insert into audit_log(kullanici_id, islem, tablo, kayit_id) values (?, ?, ?, ?)",
                kullaniciId, islem, tablo, kayitId);
    }
}
