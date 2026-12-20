package com.maltepe.odg.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/** FR-01 giriş/çıkış: kurumsal e-posta, bcrypt şifre (NFR-02), 5 hatalı denemede 15 dk kilit. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record GirisIstegi(String email, String sifre) {}

    static final int AZAMI_HATALI_GIRIS = 5;

    private final JdbcTemplate jdbc;
    private final Olaylar olaylar;
    private final BCryptPasswordEncoder sifreleyici = new BCryptPasswordEncoder();

    public AuthController(JdbcTemplate jdbc, Olaylar olaylar) {
        this.jdbc = jdbc;
        this.olaylar = olaylar;
    }

    @PostMapping("/giris")
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public Kimlik giris(@RequestBody GirisIstegi istek, HttpServletRequest http) {
        String email = istek.email() == null ? "" : istek.email().trim().toLowerCase();
        if (!email.endsWith("@maltepe.edu.tr")) {
            throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-01: Sadece @maltepe.edu.tr uzantılı e-posta ile giriş yapılabilir");
        }
        List<Map<String, Object>> satirlar = jdbc.queryForList("""
                select id, email, sifre_hash, ad_soyad, rol::text as rol, hatali_giris,
                       coalesce(kilit_bitis > now(), false) as kilitli
                from kullanici where lower(email) = ?""", email);
        if (satirlar.isEmpty()) {
            throw Kimlik.hata(HttpStatus.UNAUTHORIZED, "E-posta veya şifre hatalı");
        }
        Map<String, Object> k = satirlar.get(0);
        int id = ((Number) k.get("id")).intValue();
        if (Boolean.TRUE.equals(k.get("kilitli"))) {
            throw Kimlik.hata(HttpStatus.LOCKED, "FR-01: Hesap 5 hatalı deneme nedeniyle 15 dakika kilitlendi");
        }
        if (istek.sifre() == null || !sifreleyici.matches(istek.sifre(), (String) k.get("sifre_hash"))) {
            int hatali = ((Number) k.get("hatali_giris")).intValue() + 1;
            if (hatali >= AZAMI_HATALI_GIRIS) {
                jdbc.update("update kullanici set hatali_giris = 0, kilit_bitis = now() + interval '15 minutes' where id = ?", id);
                olaylar.denetim(id, "HESAP_KILITLENDI", "kullanici", id);
                throw Kimlik.hata(HttpStatus.LOCKED, "FR-01: Hesap 5 hatalı deneme nedeniyle 15 dakika kilitlendi");
            }
            jdbc.update("update kullanici set hatali_giris = ? where id = ?", hatali, id);
            throw Kimlik.hata(HttpStatus.UNAUTHORIZED,
                    "E-posta veya şifre hatalı (kilitlenmeden önce kalan deneme: " + (AZAMI_HATALI_GIRIS - hatali) + ")");
        }
        jdbc.update("update kullanici set hatali_giris = 0, kilit_bitis = null where id = ?", id);

        HttpSession eski = http.getSession(false);
        if (eski != null) eski.invalidate();               // oturum sabitleme saldırısına karşı yeni oturum
        Kimlik kimlik = new Kimlik(id, (String) k.get("rol"), (String) k.get("ad_soyad"), (String) k.get("email"));
        http.getSession(true).setAttribute(Kimlik.OTURUM_ANAHTARI, kimlik);
        olaylar.denetim(id, "GIRIS", "kullanici", id);
        return kimlik;
    }

    @PostMapping("/cikis")
    public Map<String, String> cikis(HttpSession oturum) {
        oturum.invalidate();
        return Map.of("durum", "çıkış yapıldı");
    }

    @GetMapping("/ben")
    public Kimlik ben(HttpSession oturum) {
        return Kimlik.gerekli(oturum);
    }
}
