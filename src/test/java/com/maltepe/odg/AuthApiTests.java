package com.maltepe.odg;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** FR-01 giriş ve FR-02 rol tabanlı yetkilendirme. */
class AuthApiTests extends ApiTestBase {

    private org.springframework.test.web.servlet.ResultActions dene(String email, String sifre) throws Exception {
        return mvc.perform(post("/api/auth/giris").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "sifre", sifre))));
    }

    @Test
    void dogruSifreIleGirisRolDoner_FR01() throws Exception {
        dene(DANISMAN, SIFRE).andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("DANISMAN"))
                .andExpect(jsonPath("$.adSoyad").value("Emre Olca"));
    }

    @Test
    void kurumDisiEpostaReddedilir_FR01() throws Exception {
        dene("biri@gmail.com", SIFRE).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata").value(org.hamcrest.Matchers.startsWith("FR-01")));
    }

    @Test
    void yanlisSifre401VeKalanDenemeSayisi_FR01() throws Exception {
        dene(ALI, "yanlis").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.hata").value(org.hamcrest.Matchers.containsString("kalan deneme: 4")));
    }

    @Test
    void besHataliDenemedeHesapKilitlenir_FR01() throws Exception {
        for (int i = 0; i < 4; i++) dene(AYSE, "yanlis").andExpect(status().isUnauthorized());
        dene(AYSE, "yanlis").andExpect(status().isLocked());
        dene(AYSE, SIFRE).andExpect(status().isLocked());   // doğru şifre de 15 dk boyunca reddedilir
    }

    @Test
    void oturumsuzErisim401() throws Exception {
        mvc.perform(get("/api/randevular")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/projeler")).andExpect(status().isUnauthorized());
    }

    @Test
    void sistemDurumuHerkeseAcik() throws Exception {
        mvc.perform(get("/api/health/db")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void ogrenciKoordinatorEkraninaErisemez_FR02() throws Exception {
        MockHttpSession ali = giris(ALI);
        getJson(ali, "/api/atamalar").andExpect(status().isForbidden());
        getJson(ali, "/api/rapor").andExpect(status().isForbidden());
        getJson(ali, "/api/kullanicilar").andExpect(status().isForbidden());
    }

    @Test
    void ogrenciSlotAcamaz_FR02() throws Exception {
        postJson(giris(ALI), "/api/slotlar", Map.of("baslangic", gunSonra(5, 10).toString(),
                "bitis", gunSonra(5, 10).plusMinutes(30).toString(), "yer", "x")).andExpect(status().isForbidden());
    }

    @Test
    void cikistanSonraOturumKapanir() throws Exception {
        MockHttpSession ali = giris(ALI);
        getJson(ali, "/api/auth/ben").andExpect(status().isOk());
        postJson(ali, "/api/auth/cikis", null).andExpect(status().isOk());
        mvc.perform(get("/api/auth/ben")).andExpect(status().isUnauthorized());
    }
}
