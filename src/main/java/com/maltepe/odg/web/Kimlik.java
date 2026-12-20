package com.maltepe.odg.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.Serializable;
import java.util.Arrays;

/** Oturumdaki kullanıcı (FR-01) ve rol kontrolleri (FR-02). */
public record Kimlik(int id, String rol, String adSoyad, String email) implements Serializable {

    public static final String OTURUM_ANAHTARI = "odg.kimlik";

    /** Oturum yoksa 401 döner. */
    public static Kimlik gerekli(HttpSession oturum) {
        Object o = oturum == null ? null : oturum.getAttribute(OTURUM_ANAHTARI);
        if (o instanceof Kimlik k) return k;
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Oturum açmanız gerekiyor");
    }

    /** Rol listede yoksa 403 döner (FR-02). */
    public Kimlik rol(String... roller) {
        if (!Arrays.asList(roller).contains(rol)) throw yasak();
        return this;
    }

    public boolean ogrenci() { return "OGRENCI".equals(rol); }
    public boolean danisman() { return "DANISMAN".equals(rol); }
    public boolean koordinator() { return "KOORDINATOR".equals(rol) || "YONETICI".equals(rol); }

    public static ResponseStatusException yasak() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "FR-02: Bu işlem için yetkiniz yok");
    }

    public static ResponseStatusException hata(HttpStatus durum, String mesaj) {
        return new ResponseStatusException(durum, mesaj);
    }
}
