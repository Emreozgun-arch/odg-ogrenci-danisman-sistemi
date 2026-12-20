package com.maltepe.odg;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Proje, aşama, teslim ve değerlendirme: FR-10..FR-13, BR-06, BR-07; bildirim ve rapor: FR-14..FR-16. */
class ProjeApiTests extends ApiTestBase {

    private ResultActions yukle(MockHttpSession oturum, int asamaId, String ad, byte[] icerik) throws Exception {
        return mvc.perform(multipart("/api/asamalar/" + asamaId + "/teslim")
                .file(new MockMultipartFile("dosya", ad, "application/octet-stream", icerik)).session(oturum));
    }

    /** Mehmet'in (id 5) projesini oluşturup danışmana onaylatır, bir aşama ekler; aşama id'sini döner. */
    private int aktifProjeVeAsama(String sonTarih) throws Exception {
        var r = postJson(giris(MEHMET), "/api/projeler", Map.of("baslik", "Test Projesi", "aciklama", "deneme"));
        r.andExpect(status().isOk()).andExpect(jsonPath("$.durum").value("ONAY_BEKLIYOR"));
        int projeId = govde(r).get("id").asInt();
        MockHttpSession d = giris(DANISMAN);
        postJson(d, "/api/projeler/" + projeId + "/onayla", null).andExpect(status().isOk());
        var a = postJson(d, "/api/projeler/" + projeId + "/asamalar", Map.of("baslik", "Tasarım", "aciklama", "Sınıf ve sıralama diyagramları", "sonTarih", sonTarih));
        a.andExpect(status().isOk());
        return govde(a).get("id").asInt();
    }

    @Test
    void projeBasligiZorunlu_FR10() throws Exception {
        postJson(giris(MEHMET), "/api/projeler", Map.of("baslik", " "))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.hata").value(startsWith("FR-10")));
    }

    @Test
    void projeBasligiDonemdeBenzersiz_FR10() throws Exception {
        postJson(giris(MEHMET), "/api/projeler", Map.of("baslik", "Öğrenci-Danışman Görüşme ve Proje Takip Sistemi"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("FR-10")));
    }

    @Test
    void ekipArkadasiAyniDanismanaBagliOlmali_BR06() throws Exception {
        postJson(giris(MEHMET), "/api/projeler", Map.of("baslik", "X", "ekipArkadasiNo", "230706004"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-06")));
    }

    @Test
    void projesiOlanOgrenciIkinciProjeAcamaz_FR10() throws Exception {
        postJson(giris(ALI), "/api/projeler", Map.of("baslik", "İkinci proje")).andExpect(status().isConflict());
    }

    @Test
    void projeDanismanOnayiylaAktifOlur_FR10() throws Exception {
        aktifProjeVeAsama("2027-01-15T23:59");
        JsonNode p = govde(getJson(giris(MEHMET), "/api/projeler")).get(0);
        assertThat(p.get("durum").asText()).isEqualTo("AKTIF");
        assertThat(p.get("asamalar").get(0).get("sira").asInt()).isEqualTo(1);
        assertThat(p.get("asamalar").get(0).get("aciklama").asText()).isEqualTo("Sınıf ve sıralama diyagramları");
    }

    @Test
    void gorevAciklamasiZorunlu_FR11() throws Exception {
        int projeId = jdbc.queryForObject("select id from proje where danisman_id = 1 and durum = 'AKTIF' limit 1", Integer.class);
        postJson(giris(DANISMAN), "/api/projeler/" + projeId + "/asamalar", Map.of("baslik", "Test raporu", "aciklama", " ", "sonTarih", "2027-01-15T23:59"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.hata").value(startsWith("FR-11")));
    }

    @Test
    void sadeceProjeninDanismaniGorevAtar_FR11_FR02() throws Exception {
        int projeId = jdbc.queryForObject("select id from proje where danisman_id = 1 and durum = 'AKTIF' limit 1", Integer.class);
        Map<String, Object> gorev = Map.of("baslik", "X", "aciklama", "Y", "sonTarih", "2027-01-15T23:59");
        postJson(giris(DANISMAN_2), "/api/projeler/" + projeId + "/asamalar", gorev).andExpect(status().isForbidden());
        postJson(giris(ALI), "/api/projeler/" + projeId + "/asamalar", gorev).andExpect(status().isForbidden());
    }

    @Test
    void ogrenciSadeceKendiProjesiniGorur_FR02() throws Exception {
        assertThat(govde(getJson(giris(MEHMET), "/api/projeler"))).isEmpty();
        assertThat(govde(getJson(giris(ALI), "/api/projeler"))).hasSize(1);
        assertThat(govde(getJson(giris(DANISMAN_2), "/api/projeler"))).isEmpty();
    }

    @Test
    void sadeceIzinliDosyaTurleri_FR12() throws Exception {
        int asama = aktifProjeVeAsama("2027-01-15T23:59");
        yukle(giris(MEHMET), asama, "virus.exe", new byte[]{1, 2, 3})
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.hata").value(startsWith("FR-12")));
    }

    @Test
    void yirmiMbUstuDosyaReddedilir_FR12() throws Exception {
        int asama = aktifProjeVeAsama("2027-01-15T23:59");
        yukle(giris(MEHMET), asama, "buyuk.pdf", new byte[20 * 1024 * 1024 + 1]).andExpect(status().isPayloadTooLarge());
    }

    @Test
    void zamanindaTeslimGecDegil_SonraGec_BR07() throws Exception {
        int asama = aktifProjeVeAsama("2027-01-15T23:59");
        var r = yukle(giris(MEHMET), asama, "tasarim.pdf", "pdf".getBytes());
        r.andExpect(status().isOk()).andExpect(jsonPath("$.gec").value(false));
        int gecmis = aktifProjeVeAsamaIkinci("2026-01-01T10:00");
        yukle(giris(MEHMET), gecmis, "gec.zip", "zip".getBytes()).andExpect(jsonPath("$.gec").value(true));
    }

    private int aktifProjeVeAsamaIkinci(String sonTarih) throws Exception {
        int projeId = jdbc.queryForObject("select proje_id from proje_uyesi where ogrenci_id = 5", Integer.class);
        var a = postJson(giris(DANISMAN), "/api/projeler/" + projeId + "/asamalar", Map.of("baslik", "Eski", "aciklama", "Geç teslim denemesi", "sonTarih", sonTarih));
        return govde(a).get("id").asInt();
    }

    @Test
    void teslimSonrasiDegisiklikSadeceRevizyonla_FR12_FR13() throws Exception {
        int asama = aktifProjeVeAsama("2027-01-15T23:59");
        MockHttpSession m = giris(MEHMET);
        int teslim = govde(yukle(m, asama, "v1.pdf", "1".getBytes())).get("id").asInt();
        yukle(m, asama, "v2.pdf", "2".getBytes()).andExpect(status().isConflict());
        MockHttpSession d = giris(DANISMAN);
        postJson(d, "/api/teslimler/" + teslim + "/degerlendir", Map.of("karar", "REVIZYON"))
                .andExpect(status().isBadRequest());   // revizyonda geri bildirim zorunlu
        postJson(d, "/api/teslimler/" + teslim + "/degerlendir", Map.of("karar", "REVIZYON", "geriBildirim", "Sıralama diyagramı eksik"))
                .andExpect(status().isOk());
        yukle(m, asama, "v2.pdf", "2".getBytes()).andExpect(status().isOk());
        // önceki teslim ve geri bildirimi korunur
        JsonNode teslimler = govde(getJson(m, "/api/projeler")).get(0).get("asamalar").get(0).get("teslimler");
        assertThat(teslimler).hasSize(2);
        assertThat(teslimler.get(1).get("geri_bildirim").asText()).isEqualTo("Sıralama diyagramı eksik");
    }

    @Test
    void kabulAsamayiTamamlarVeIlerlemeArtar_FR11_FR13() throws Exception {
        int asama = aktifProjeVeAsama("2027-01-15T23:59");
        int teslim = govde(yukle(giris(MEHMET), asama, "son.docx", "d".getBytes())).get("id").asInt();
        postJson(giris(DANISMAN), "/api/teslimler/" + teslim + "/degerlendir", Map.of("karar", "KABUL")).andExpect(status().isOk());
        JsonNode p = govde(getJson(giris(MEHMET), "/api/projeler")).get(0);
        assertThat(p.get("ilerleme_yuzde").asInt()).isEqualTo(100);
        JsonNode bildirimler = govde(getJson(giris(MEHMET), "/api/bildirimler"));
        assertThat(bildirimler.findValuesAsText("tur")).contains("TESLIM_KABUL");
    }

    @Test
    void yuklenenDosyaIndirilir_BaskasiIndiremez() throws Exception {
        int asama = aktifProjeVeAsama("2027-01-15T23:59");
        int teslim = govde(yukle(giris(MEHMET), asama, "rapor.pdf", "icerik".getBytes())).get("id").asInt();
        mvc.perform(get("/api/teslimler/" + teslim + "/dosya").session(giris(DANISMAN))).andExpect(status().isOk());
        mvc.perform(get("/api/teslimler/" + teslim + "/dosya").session(giris(ALI))).andExpect(status().isForbidden());
    }

    @Test
    void bildirimOkunduIsaretlenir_FR14() throws Exception {
        MockHttpSession m = giris(MEHMET);
        aktifProjeVeAsama("2027-01-15T23:59");
        JsonNode b = govde(getJson(m, "/api/bildirimler")).get(0);
        postJson(m, "/api/bildirimler/" + b.get("id").asInt() + "/okundu", null).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select okundu from bildirim where id = ?", Boolean.class, b.get("id").asInt())).isTrue();
        postJson(giris(ALI), "/api/bildirimler/" + b.get("id").asInt() + "/okundu", null).andExpect(status().isNotFound());
    }

    @Test
    void ucGunKalaAsamaHatirlatmasiUretilir_FR14() throws Exception {
        int asama = aktifProjeVeAsama(java.time.LocalDateTime.now().plusDays(2).withNano(0).toString());
        var hatirlatici = org.springframework.test.util.AopTestUtils.<com.maltepe.odg.web.BildirimController>getTargetObject(
                mvc.getDispatcherServlet().getWebApplicationContext().getBean(com.maltepe.odg.web.BildirimController.class));
        assertThat(hatirlatici.hatirlatmalariUret()).isGreaterThanOrEqualTo(1);
        assertThat(hatirlatici.hatirlatmalariUret()).isZero();   // aynı hatırlatma ikinci kez üretilmez
        assertThat(govde(getJson(giris(MEHMET), "/api/bildirimler")).findValuesAsText("tur")).contains("HATIRLATMA_ASAMA");
        assertThat(asama).isPositive();
    }

    @Test
    void birOgrenciyeIkinciAktifDanismanAtanamaz_BR01() throws Exception {
        postJson(giris(KOORDINATOR), "/api/atamalar", Map.of("ogrenciId", 5, "danismanId", 6))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-01")));
    }

    @Test
    void raporSayilariVeritabaniylaEslesir_FR16() throws Exception {
        JsonNode r = govde(getJson(giris(KOORDINATOR), "/api/rapor?danismanId=1"));
        int toplam = r.get("gorusmeler").get(0).get("toplam_talep").asInt();
        Integer db = jdbc.queryForObject("""
                select count(*) from randevu r join musaitlik_slotu s on s.id = r.slot_id where s.danisman_id = 1""", Integer.class);
        assertThat(toplam).isEqualTo(db);
        mvc.perform(get("/api/rapor.csv").session(giris(KOORDINATOR))).andExpect(status().isOk());
    }

    @Test
    void danismanRapordaSadeceKendiniGorur_FR16() throws Exception {
        JsonNode r = govde(getJson(giris(DANISMAN_2), "/api/rapor"));
        assertThat(r.get("gorusmeler")).hasSize(1);
        assertThat(r.get("gorusmeler").get(0).get("danisman").asText()).isEqualTo("Zeynep Arslan");
    }
}
