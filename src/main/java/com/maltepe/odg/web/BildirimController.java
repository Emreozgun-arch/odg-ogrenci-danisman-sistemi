package com.maltepe.odg.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** FR-14: sistem içi bildirimler, okundu işaretleme ve otomatik hatırlatmalar. */
@RestController
@RequestMapping("/api/bildirimler")
@Transactional
public class BildirimController {

    private final JdbcTemplate jdbc;
    private final boolean hatirlatmaAktif;

    public BildirimController(JdbcTemplate jdbc, @Value("${odg.hatirlatma.aktif:true}") boolean hatirlatmaAktif) {
        this.jdbc = jdbc;
        this.hatirlatmaAktif = hatirlatmaAktif;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Map<String, Object>> liste(HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        return jdbc.queryForList("""
                select id, tur, mesaj, okundu, olusturma from bildirim
                where kullanici_id = ? order by olusturma desc, id desc limit 100""", k.id());
    }

    @PostMapping("/{id}/okundu")
    public Map<String, Object> okundu(@PathVariable int id, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        int n = jdbc.update("update bildirim set okundu = true where id = ? and kullanici_id = ?", id, k.id());
        if (n == 0) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Bildirim bulunamadı");
        return Map.of("id", id, "okundu", true);
    }

    @PostMapping("/okundu")
    public Map<String, Object> hepsiOkundu(HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        return Map.of("guncellenen", jdbc.update("update bildirim set okundu = true where kullanici_id = ? and not okundu", k.id()));
    }

    /**
     * FR-14 hatırlatmaları: görüşmeden 24 saat önce (öğrenci + danışman) ve aşama son tarihinden 3 gün önce (ekip).
     * Aynı hatırlatma iki kez üretilmez: mesaj sonundaki (#R id) / (#A id) etiketiyle kontrol edilir.
     */
    @Scheduled(initialDelay = 15_000, fixedDelay = 15 * 60_000)
    public void zamanlanmis() {
        if (hatirlatmaAktif) hatirlatmalariUret();
    }

    public int hatirlatmalariUret() {
        int n = jdbc.update("""
                insert into bildirim(kullanici_id, tur, mesaj)
                select x.kullanici_id, 'HATIRLATMA_RANDEVU',
                       'Hatırlatma: "' || x.konu || '" görüşmesi ' ||
                       to_char(x.baslangic at time zone 'Europe/Istanbul', 'DD.MM.YYYY HH24:MI') || ' (#R' || x.id || ')'
                from (select r.id, r.konu, s.baslangic, r.ogrenci_id as kullanici_id
                        from randevu r join musaitlik_slotu s on s.id = r.slot_id
                       where r.durum = 'ONAYLANDI' and s.baslangic between now() and now() + interval '24 hours'
                      union all
                      select r.id, r.konu, s.baslangic, s.danisman_id
                        from randevu r join musaitlik_slotu s on s.id = r.slot_id
                       where r.durum = 'ONAYLANDI' and s.baslangic between now() and now() + interval '24 hours') x
                where not exists (select 1 from bildirim b where b.kullanici_id = x.kullanici_id
                                  and b.tur = 'HATIRLATMA_RANDEVU' and b.mesaj like '%(#R' || x.id || ')')""");
        n += jdbc.update("""
                insert into bildirim(kullanici_id, tur, mesaj)
                select u.ogrenci_id, 'HATIRLATMA_ASAMA',
                       'Hatırlatma: "' || a.baslik || '" aşamasının son tarihi ' ||
                       to_char(a.son_tarih at time zone 'Europe/Istanbul', 'DD.MM.YYYY HH24:MI') || ' (#A' || a.id || ')'
                from asama a join proje p on p.id = a.proje_id join proje_uyesi u on u.proje_id = p.id
                where p.durum = 'AKTIF' and not a.tamamlandi
                  and a.son_tarih between now() and now() + interval '3 days'
                  and not exists (select 1 from bildirim b where b.kullanici_id = u.ogrenci_id
                                  and b.tur = 'HATIRLATMA_ASAMA' and b.mesaj like '%(#A' || a.id || ')')""");
        return n;
    }
}
