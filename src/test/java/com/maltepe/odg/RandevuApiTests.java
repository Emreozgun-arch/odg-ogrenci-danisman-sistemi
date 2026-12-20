package com.maltepe.odg;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Slot ve randevu akışı: FR-03..FR-09, BR-02..BR-05, BR-08, BR-09. */
class RandevuApiTests extends ApiTestBase {

    @Test
    void danismanSlotAcar_TekrarlayanSlot_FR03() throws Exception {
        var r = postJson(giris(DANISMAN), "/api/slotlar", Map.of("baslangic", gunSonra(5, 9).toString(),
                "bitis", gunSonra(5, 9).plusMinutes(30).toString(), "yer", "Teams", "online", true, "haftaSayisi", 3));
        r.andExpect(status().isOk());
        assertThat(govde(r).get("slotlar")).hasSize(3);
    }

    @Test
    void slotSuresi15ile60DakikaArasinda_BR09() throws Exception {
        postJson(giris(DANISMAN), "/api/slotlar", Map.of("baslangic", gunSonra(5, 9).toString(),
                "bitis", gunSonra(5, 9).plusMinutes(90).toString(), "yer", "B312"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-09")));
    }

    @Test
    void cakisanSlotAcilamaz_BR09() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        slotAc(d, gunSonra(6, 10), 30);
        postJson(d, "/api/slotlar", Map.of("baslangic", gunSonra(6, 10).plusMinutes(15).toString(),
                "bitis", gunSonra(6, 10).plusMinutes(45).toString(), "yer", "B312"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-09")));
    }

    @Test
    void ogrenciSadeceKendiDanismanininSlotlariniGorur_FR04() throws Exception {
        int slot = slotAc(giris(DANISMAN), gunSonra(7, 10), 30);
        JsonNode mehmetGorur = govde(getJson(giris(MEHMET), "/api/slotlar"));
        JsonNode canGorur = govde(getJson(giris(CAN), "/api/slotlar"));
        assertThat(mehmetGorur.findValuesAsText("id")).contains(String.valueOf(slot));
        assertThat(canGorur.findValuesAsText("id")).doesNotContain(String.valueOf(slot));
    }

    @Test
    void baskaDanismaninSlotunaTalepOlusturulamaz_FR04() throws Exception {
        int slot = slotAc(giris(DANISMAN), gunSonra(7, 11), 30);
        postJson(giris(CAN), "/api/randevular", Map.of("slotId", slot, "konu", "Deneme"))
                .andExpect(status().isForbidden());
    }

    @Test
    void konuZorunlu_FR05() throws Exception {
        int slot = slotAc(giris(DANISMAN), gunSonra(7, 12), 30);
        postJson(giris(MEHMET), "/api/randevular", Map.of("slotId", slot, "konu", "  "))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.hata").value(startsWith("FR-05")));
    }

    @Test
    void talepBeklemedeOlusurVeDanismanaBildirimGider_FR05_FR14() throws Exception {
        int slot = slotAc(giris(DANISMAN), gunSonra(8, 10), 30);
        int id = talepEt(giris(MEHMET), slot, "Tez konusu");
        assertThat(jdbc.queryForObject("select durum::text from randevu where id = ?", String.class, id)).isEqualTo("BEKLEMEDE");
        JsonNode bildirimler = govde(getJson(giris(DANISMAN), "/api/bildirimler"));
        assertThat(bildirimler.get(0).get("tur").asText()).isEqualTo("RANDEVU_TALEBI");
    }

    @Test
    void yirmiDortSaattenAzKalanSlotaTalepOlusturulamaz_BR02() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        var bas = java.time.LocalDateTime.now().plusHours(5).withSecond(0).withNano(0);
        int slot = slotAc(d, bas, 30);
        postJson(giris(MEHMET), "/api/randevular", Map.of("slotId", slot, "konu", "Acil"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-02")));
    }

    @Test
    void enFazlaIkiBekleyenTalep_BR05() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        MockHttpSession m = giris(AYSE);   // seed'de bekleyen talebi yok
        talepEt(m, slotAc(d, gunSonra(9, 9), 30), "1");
        talepEt(m, slotAc(d, gunSonra(9, 10), 30), "2");
        postJson(m, "/api/randevular", Map.of("slotId", slotAc(d, gunSonra(9, 11), 30), "konu", "3"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-05")));
    }

    @Test
    void onaylanincaAyniSlottakiDigerTalepOtomatikReddedilir_BR04_FR06() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        int slot = slotAc(d, gunSonra(10, 10), 30);
        int mehmetTalebi = talepEt(giris(MEHMET), slot, "A");
        int aliTalebi = talepEt(giris(ALI), slot, "B");
        postJson(d, "/api/randevular/" + mehmetTalebi + "/onayla", null).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select durum::text from randevu where id = ?", String.class, aliTalebi)).isEqualTo("REDDEDILDI");
        // dolu slot öğrenci listesinde artık görünmez (FR-04)
        assertThat(govde(getJson(giris(AYSE), "/api/slotlar")).findValuesAsText("id")).doesNotContain(String.valueOf(slot));
    }

    @Test
    void redGerekcesiZorunlu_FR06() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        int id = talepEt(giris(MEHMET), slotAc(d, gunSonra(10, 11), 30), "A");
        postJson(d, "/api/randevular/" + id + "/reddet", Map.of("gerekce", "")).andExpect(status().isBadRequest());
        postJson(d, "/api/randevular/" + id + "/reddet", Map.of("gerekce", "O gün toplantım var")).andExpect(status().isOk());
    }

    @Test
    void baskaDanismanTalebiOnaylayamaz_FR02() throws Exception {
        int id = talepEt(giris(MEHMET), slotAc(giris(DANISMAN), gunSonra(10, 12), 30), "A");
        postJson(giris(DANISMAN_2), "/api/randevular/" + id + "/onayla", null).andExpect(status().isForbidden());
    }

    @Test
    void ogrenciIkiSaattenAzKalaIptalEdemez_DanismanEdebilir_BR03() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        int slot = slotAc(d, gunSonra(11, 10), 30);
        int id = talepEt(giris(MEHMET), slot, "A");
        postJson(d, "/api/randevular/" + id + "/onayla", null).andExpect(status().isOk());
        // görüşmeyi 1 saat sonraya çek (test verisi)
        jdbc.update("update musaitlik_slotu set baslangic = now() + interval '1 hour', bitis = now() + interval '90 minutes' where id = ?", slot);
        postJson(giris(MEHMET), "/api/randevular/" + id + "/iptal", Map.of("gerekce", "Hastayım"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-03")));
        postJson(d, "/api/randevular/" + id + "/iptal", Map.of("gerekce", "Toplantı çıktı")).andExpect(status().isOk());
    }

    @Test
    void iptalEdilenSlotTekrarMusaitOlur_FR07() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        int slot = slotAc(d, gunSonra(11, 11), 30);
        MockHttpSession m = giris(MEHMET);
        int id = talepEt(m, slot, "A");
        postJson(d, "/api/randevular/" + id + "/onayla", null).andExpect(status().isOk());
        postJson(m, "/api/randevular/" + id + "/iptal", Map.of("gerekce", "Sınavım var")).andExpect(status().isOk());
        assertThat(govde(getJson(giris(AYSE), "/api/slotlar")).findValuesAsText("id")).contains(String.valueOf(slot));
    }

    @Test
    void notSadeceTamamlananRandevuyaGirilir_FR08() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        int id = talepEt(giris(MEHMET), slotAc(d, gunSonra(12, 10), 30), "A");
        postJson(d, "/api/randevular/" + id + "/onayla", null).andExpect(status().isOk());
        postJson(d, "/api/randevular/" + id + "/not", Map.of("metin", "x")).andExpect(status().isConflict());
        postJson(d, "/api/randevular/" + id + "/sonuc?durum=TAMAMLANDI", null).andExpect(status().isOk());
        var r = postJson(d, "/api/randevular/" + id + "/not", Map.of("metin", "Kapsam netleşti",
                "aksiyonlar", List.of(Map.of("aciklama", "Use case diyagramını güncelle", "sonTarih", "2026-12-30"))));
        r.andExpect(status().isOk());
        assertThat(govde(r).get("aksiyonSayisi").asInt()).isEqualTo(1);
    }

    @Test
    void ogrenciNotGiremez_BR08() throws Exception {
        postJson(giris(ALI), "/api/randevular/1/not", Map.of("metin", "x")).andExpect(status().isForbidden());
    }

    @Test
    void notGorusmedenSonra48SaatIcindeGirilir_BR08() throws Exception {
        MockHttpSession d = giris(DANISMAN);
        int slot = slotAc(d, gunSonra(12, 11), 30);
        int id = talepEt(giris(MEHMET), slot, "A");
        postJson(d, "/api/randevular/" + id + "/onayla", null).andExpect(status().isOk());
        postJson(d, "/api/randevular/" + id + "/sonuc", null).andExpect(status().isOk());
        jdbc.update("update musaitlik_slotu set baslangic = now() - interval '3 days', bitis = now() - interval '3 days' + interval '30 minutes' where id = ?", slot);
        postJson(d, "/api/randevular/" + id + "/not", Map.of("metin", "geç not"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.hata").value(startsWith("BR-08")));
    }

    @Test
    void ogrenciSadeceKendiRandevulariniGorur_FR09() throws Exception {
        JsonNode liste = govde(getJson(giris(ALI), "/api/randevular"));
        assertThat(liste.findValuesAsText("ogrenci")).isNotEmpty().allMatch("Ali Yılmaz"::equals);
    }

    @Test
    void randevularDurumaGoreFiltrelenir_FR09() throws Exception {
        JsonNode liste = govde(getJson(giris(DANISMAN), "/api/randevular?durum=REDDEDILDI"));
        assertThat(liste.findValuesAsText("durum")).isNotEmpty().allMatch("REDDEDILDI"::equals);
    }
}
