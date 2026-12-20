package com.maltepe.odg.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** FR-15 öğrenci-danışman ataması ve FR-16 raporlama. */
@RestController
@RequestMapping("/api")
@Transactional
public class KoordinatorController {

    public record AtamaIstegi(Integer ogrenciId, Integer danismanId, String donem) {}

    private final JdbcTemplate jdbc;
    private final Olaylar olaylar;
    private final String donem;

    public KoordinatorController(JdbcTemplate jdbc, Olaylar olaylar, @Value("${odg.donem}") String donem) {
        this.jdbc = jdbc;
        this.olaylar = olaylar;
        this.donem = donem;
    }

    @GetMapping("/atamalar")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> atamalar(HttpSession oturum) {
        Kimlik.gerekli(oturum).rol("KOORDINATOR", "YONETICI");
        return jdbc.queryForList("""
                select a.id, a.donem, a.aktif, o.id as ogrenci_id, o.ad_soyad as ogrenci, o.ogrenci_no,
                       d.id as danisman_id, d.ad_soyad as danisman
                from danisman_atamasi a join kullanici o on o.id = a.ogrenci_id join kullanici d on d.id = a.danisman_id
                order by a.aktif desc, o.ad_soyad""");
    }

    /** FR-15: tekil atama; bir dönemde tek aktif danışman kuralı (BR-01) DB'deki tekil indeksle korunur. */
    @PostMapping("/atamalar")
    public Map<String, Object> ata(@RequestBody AtamaIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("KOORDINATOR", "YONETICI");
        if (istek.ogrenciId() == null || istek.danismanId() == null) {
            throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-15: Öğrenci ve danışman seçilmelidir");
        }
        if (!rolu(istek.ogrenciId(), "OGRENCI")) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-15: Seçilen kişi öğrenci değil");
        if (!rolu(istek.danismanId(), "DANISMAN")) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-15: Seçilen kişi danışman değil");
        String d = istek.donem() == null || istek.donem().isBlank() ? donem : istek.donem().trim();
        Integer id = jdbc.queryForObject("""
                insert into danisman_atamasi(ogrenci_id, danisman_id, donem) values (?, ?, ?) returning id""",
                Integer.class, istek.ogrenciId(), istek.danismanId(), d);
        olaylar.bildir(istek.ogrenciId(), "DANISMAN_ATAMA", "Danışmanınız atandı (" + d + ")");
        olaylar.denetim(k.id(), "ATAMA", "danisman_atamasi", id);
        return Map.of("id", id);
    }

    @PostMapping("/atamalar/{id}/pasif")
    public Map<String, Object> pasif(@PathVariable int id, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("KOORDINATOR", "YONETICI");
        if (jdbc.update("update danisman_atamasi set aktif = false where id = ?", id) == 0) {
            throw Kimlik.hata(HttpStatus.NOT_FOUND, "Atama bulunamadı");
        }
        olaylar.denetim(k.id(), "ATAMA_PASIF", "danisman_atamasi", id);
        return Map.of("id", id, "aktif", false);
    }

    /** FR-16: danışman başına görüşme sayıları, iptal oranı ve proje ilerlemesi. Danışman sadece kendini görür. */
    @GetMapping("/rapor")
    @Transactional(readOnly = true)
    public Map<String, Object> rapor(@RequestParam(required = false) LocalDate baslangic,
                                     @RequestParam(required = false) LocalDate bitis,
                                     @RequestParam(required = false) Integer danismanId,
                                     HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        if (k.danisman()) danismanId = k.id();
        else k.rol("KOORDINATOR", "YONETICI");

        StringBuilder kosul = new StringBuilder();
        List<Object> p = new ArrayList<>();
        if (baslangic != null) { kosul.append(" and s.baslangic >= ?"); p.add(baslangic.atStartOfDay(RandevuController.SAAT_DILIMI).toOffsetDateTime()); }
        if (bitis != null) { kosul.append(" and s.baslangic < ?"); p.add(bitis.plusDays(1).atStartOfDay(RandevuController.SAAT_DILIMI).toOffsetDateTime()); }
        String danismanKosulu = "";
        if (danismanId != null) { danismanKosulu = " and d.id = ?"; p.add(danismanId); }

        List<Map<String, Object>> gorusmeler = jdbc.queryForList("""
                select d.id as danisman_id, d.ad_soyad as danisman,
                       count(r.id) as toplam_talep,
                       count(r.id) filter (where r.durum = 'BEKLEMEDE') as bekleyen,
                       count(r.id) filter (where r.durum = 'ONAYLANDI') as onayli,
                       count(r.id) filter (where r.durum = 'TAMAMLANDI') as tamamlanan,
                       count(r.id) filter (where r.durum = 'REDDEDILDI') as reddedilen,
                       count(r.id) filter (where r.durum = 'IPTAL') as iptal,
                       count(r.id) filter (where r.durum = 'GELMEDI') as gelmedi,
                       coalesce(round(100.0 * count(r.id) filter (where r.durum = 'IPTAL') / nullif(count(r.id), 0), 1), 0) as iptal_orani
                from kullanici d
                left join musaitlik_slotu s on s.danisman_id = d.id %s
                left join randevu r on r.slot_id = s.id
                where d.rol = 'DANISMAN' %s
                group by d.id, d.ad_soyad order by d.ad_soyad""".formatted(kosul, danismanKosulu), p.toArray());

        List<Map<String, Object>> projeler = danismanId == null
                ? jdbc.queryForList(PROJE_SQL.formatted(""))
                : jdbc.queryForList(PROJE_SQL.formatted("where p.danisman_id = ?"), danismanId);

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("gorusmeler", gorusmeler);
        sonuc.put("projeler", projeler);
        return sonuc;
    }

    private static final String PROJE_SQL = """
            select p.id, p.baslik, p.durum, d.ad_soyad as danisman, v.asama_sayisi, v.tamamlanan, v.ilerleme_yuzde
            from proje p join kullanici d on d.id = p.danisman_id join v_proje_ilerleme v on v.id = p.id
            %s order by p.id""";

    /** FR-16: Excel'de açılan CSV (UTF-8 BOM, noktalı virgül ayraçlı). */
    @GetMapping("/rapor.csv")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> raporCsv(@RequestParam(required = false) LocalDate baslangic,
                                           @RequestParam(required = false) LocalDate bitis,
                                           @RequestParam(required = false) Integer danismanId,
                                           HttpSession oturum) {
        Map<String, Object> r = rapor(baslangic, bitis, danismanId, oturum);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Görüşme raporu;").append(baslangic == null ? "" : baslangic).append(" - ").append(bitis == null ? "" : bitis).append('\n');
        sb.append("Danışman;Toplam talep;Bekleyen;Onaylı;Tamamlanan;Reddedilen;İptal;Gelmedi;İptal oranı (%)\n");
        for (Map<String, Object> g : liste(r.get("gorusmeler"))) {
            sb.append(String.join(";", s(g.get("danisman")), s(g.get("toplam_talep")), s(g.get("bekleyen")), s(g.get("onayli")),
                    s(g.get("tamamlanan")), s(g.get("reddedilen")), s(g.get("iptal")), s(g.get("gelmedi")), s(g.get("iptal_orani")))).append('\n');
        }
        sb.append("\nProje;Durum;Danışman;Aşama;Tamamlanan;İlerleme (%)\n");
        for (Map<String, Object> p : liste(r.get("projeler"))) {
            sb.append(String.join(";", s(p.get("baslik")), s(p.get("durum")), s(p.get("danisman")), s(p.get("asama_sayisi")),
                    s(p.get("tamamlanan")), s(p.get("ilerleme_yuzde")))).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=odg-rapor.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> liste(Object o) { return (List<Map<String, Object>>) o; }

    private static String s(Object o) { return o == null ? "" : o.toString().replace(";", ","); }

    private boolean rolu(int id, String rol) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists (select 1 from kullanici where id = ? and rol::text = ?)", Boolean.class, id, rol));
    }
}
