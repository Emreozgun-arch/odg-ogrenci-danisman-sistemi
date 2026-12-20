package com.maltepe.odg.web;

import com.maltepe.odg.model.*;
import com.maltepe.odg.repository.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sistem durumu (herkese açık) ve kullanıcı listesi (koordinatör / danışman). */
@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class OdgController {

    public record KullaniciDto(Integer id, String email, String adSoyad, KullaniciRol rol, String ogrenciNo) {}
    public record ProjeIlerlemeDto(Integer id, String baslik, Long asamaSayisi, Long tamamlanan, BigDecimal ilerlemeYuzde) {}

    private final JdbcTemplate jdbc;
    private final KullaniciRepository kullanicilar;
    private final ProjeIlerlemeRepository ilerleme;

    public OdgController(JdbcTemplate jdbc, KullaniciRepository kullanicilar, ProjeIlerlemeRepository ilerleme) {
        this.jdbc = jdbc;
        this.kullanicilar = kullanicilar;
        this.ilerleme = ilerleme;
    }

    /** Veritabanı bağlantı kontrolü (oturum gerektirmez). */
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
    public List<KullaniciDto> kullanicilar(HttpSession oturum) {
        Kimlik.gerekli(oturum).rol("KOORDINATOR", "YONETICI", "DANISMAN");
        return kullanicilar.findAll().stream()
                .map(k -> new KullaniciDto(k.getId(), k.getEmail(), k.getAdSoyad(), k.getRol(), k.getOgrenciNo()))
                .toList();
    }

    @GetMapping("/projeler/ilerleme")
    public List<ProjeIlerlemeDto> projeIlerleme(HttpSession oturum) {
        Kimlik.gerekli(oturum).rol("KOORDINATOR", "YONETICI");
        return ilerleme.findAll().stream()
                .map(p -> new ProjeIlerlemeDto(p.getId(), p.getBaslik(), p.getAsamaSayisi(), p.getTamamlanan(), p.getIlerlemeYuzde()))
                .toList();
    }
}
