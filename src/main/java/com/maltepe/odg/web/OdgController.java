package com.maltepe.odg.web;

import com.maltepe.odg.model.*;
import com.maltepe.odg.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Modellerin veritabanından okunduğunu gösteren basit REST uç noktaları (Sprint 4). */
@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class OdgController {

    public record KullaniciDto(Integer id, String email, String adSoyad, KullaniciRol rol, String ogrenciNo) {}
    public record RandevuDto(Integer id, String konu, RandevuDurum durum, String ogrenci, OffsetDateTime baslangic, String yer) {}
    public record ProjeIlerlemeDto(Integer id, String baslik, Long asamaSayisi, Long tamamlanan, BigDecimal ilerlemeYuzde) {}

    private final JdbcTemplate jdbc;
    private final KullaniciRepository kullanicilar;
    private final RandevuRepository randevular;
    private final ProjeIlerlemeRepository ilerleme;

    public OdgController(JdbcTemplate jdbc, KullaniciRepository kullanicilar,
                         RandevuRepository randevular, ProjeIlerlemeRepository ilerleme) {
        this.jdbc = jdbc;
        this.kullanicilar = kullanicilar;
        this.randevular = randevular;
        this.ilerleme = ilerleme;
    }

    /** Veritabanı bağlantı kontrolü. */
    @GetMapping("/health/db")
    public Map<String, Object> dbHealth() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "UP");
        m.put("database", jdbc.queryForObject("select current_database()", String.class));
        m.put("postgres", jdbc.queryForObject("show server_version", String.class));
        m.put("tabloSayisi", jdbc.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'odg' and table_type = 'BASE TABLE'",
                Integer.class));
        return m;
    }

    @GetMapping("/kullanicilar")
    public List<KullaniciDto> kullanicilar() {
        return kullanicilar.findAll().stream()
                .map(k -> new KullaniciDto(k.getId(), k.getEmail(), k.getAdSoyad(), k.getRol(), k.getOgrenciNo()))
                .toList();
    }

    @GetMapping("/kullanicilar/{id}")
    public ResponseEntity<KullaniciDto> kullanici(@PathVariable Integer id) {
        return kullanicilar.findById(id)
                .map(k -> new KullaniciDto(k.getId(), k.getEmail(), k.getAdSoyad(), k.getRol(), k.getOgrenciNo()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/randevular")
    public List<RandevuDto> randevular() {
        return randevular.findAll().stream()
                .map(r -> new RandevuDto(r.getId(), r.getKonu(), r.getDurum(), r.getOgrenci().getAdSoyad(),
                        r.getSlot().getBaslangic(), r.getSlot().getYer()))
                .toList();
    }

    @GetMapping("/projeler/ilerleme")
    public List<ProjeIlerlemeDto> projeIlerleme() {
        return ilerleme.findAll().stream()
                .map(p -> new ProjeIlerlemeDto(p.getId(), p.getBaslik(), p.getAsamaSayisi(), p.getTamamlanan(), p.getIlerlemeYuzde()))
                .toList();
    }
}
