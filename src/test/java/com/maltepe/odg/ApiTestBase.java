package com.maltepe.odg;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API (entegrasyon) testleri için ortak yardımcılar.
 * Gerçek odg_db üzerinde çalışır; her test kendi transaction'ında koşar ve sonunda geri alınır.
 * Örnek kullanıcılar db/seed.sql'dendir; hepsinin şifresi Odg2026!.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {"odg.hatirlatma.aktif=false", "odg.upload-dir=target/test-uploads"})
abstract class ApiTestBase {

    static final String SIFRE = "Odg2026!";
    static final String DANISMAN = "emreolca@maltepe.edu.tr";         // id 1
    static final String DANISMAN_2 = "zeynep.arslan@maltepe.edu.tr";  // id 6
    static final String KOORDINATOR = "koordinator@maltepe.edu.tr";   // id 2
    static final String ALI = "230706001@maltepe.edu.tr";             // id 3, projede (Emre Olca)
    static final String AYSE = "230706002@maltepe.edu.tr";            // id 4, projede (Emre Olca)
    static final String MEHMET = "230706003@maltepe.edu.tr";          // id 5, projesiz (Emre Olca)
    static final String CAN = "230706004@maltepe.edu.tr";             // id 7, projesiz (Zeynep Arslan)

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    MockHttpSession giris(String email) throws Exception {
        // giriş sonrası oturum yenilenir (oturum sabitleme koruması), bu yüzden yanıttaki oturum alınır
        return (MockHttpSession) mvc.perform(post("/api/auth/giris").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("email", email, "sifre", SIFRE))))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    ResultActions postJson(MockHttpSession oturum, String url, Object govde) throws Exception {
        var istek = post(url).session(oturum).contentType(MediaType.APPLICATION_JSON);
        if (govde != null) istek.content(json.writeValueAsString(govde));
        return mvc.perform(istek);
    }

    ResultActions getJson(MockHttpSession oturum, String url) throws Exception {
        return mvc.perform(get(url).session(oturum));
    }

    JsonNode govde(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    /** Şimdiden gün sonra saat 10:00'da 30 dakikalık slot zamanı (yerel saat). */
    static LocalDateTime gunSonra(int gun, int saat) {
        return LocalDateTime.now().truncatedTo(ChronoUnit.DAYS).plusDays(gun).withHour(saat);
    }

    /** Danışman 1'in (Emre Olca) yeni bir slot açması; slot id'sini döner. */
    int slotAc(MockHttpSession danisman, LocalDateTime baslangic, int dakika) throws Exception {
        var r = postJson(danisman, "/api/slotlar", java.util.Map.of(
                "baslangic", baslangic.toString(), "bitis", baslangic.plusMinutes(dakika).toString(), "yer", "B Blok 312"));
        r.andExpect(status().isOk());
        return govde(r).get("slotlar").get(0).asInt();
    }

    int talepEt(MockHttpSession ogrenci, int slotId, String konu) throws Exception {
        var r = postJson(ogrenci, "/api/randevular", java.util.Map.of("slotId", slotId, "konu", konu));
        r.andExpect(status().isOk());
        return govde(r).get("id").asInt();
    }
}
