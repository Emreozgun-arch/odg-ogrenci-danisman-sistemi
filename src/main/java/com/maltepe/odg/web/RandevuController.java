package com.maltepe.odg.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/**
 * Müsaitlik slotları ve randevu akışı: FR-03..FR-09.
 * BR-02, BR-04, BR-05 ve BR-09 veritabanı trigger/kısıtlarıyla da korunur; burada ek olarak
 * yetki (FR-02), BR-03 ve BR-08 kontrol edilir.
 */
@RestController
@RequestMapping("/api")
@Transactional
public class RandevuController {

    public record SlotIstegi(LocalDateTime baslangic, LocalDateTime bitis, String yer, Boolean online, Integer haftaSayisi) {}
    public record TalepIstegi(Integer slotId, String konu, String aciklama) {}
    public record GerekceIstegi(String gerekce) {}
    public record AksiyonIstegi(String aciklama, LocalDate sonTarih) {}
    public record NotIstegi(String metin, List<AksiyonIstegi> aksiyonlar) {}

    static final ZoneId SAAT_DILIMI = ZoneId.of("Europe/Istanbul");

    private final JdbcTemplate jdbc;
    private final Olaylar olaylar;

    public RandevuController(JdbcTemplate jdbc, Olaylar olaylar) {
        this.jdbc = jdbc;
        this.olaylar = olaylar;
    }

    // ---------------------------------------------------------------- slotlar

    /** FR-04: öğrenci sadece kendi danışmanının boş ve gelecekteki slotlarını görür; danışman kendi slotlarını. */
    @GetMapping("/slotlar")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> slotlar(HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        if (k.ogrenci()) {
            Integer danisman = danismani(k.id());
            if (danisman == null) return List.of();
            return jdbc.queryForList("""
                    select s.id, s.baslangic, s.bitis, s.yer, s.online,
                           s.baslangic >= now() + interval '24 hours' as talep_edilebilir,
                           exists (select 1 from randevu r where r.slot_id = s.id and r.ogrenci_id = ?
                                   and r.durum in ('BEKLEMEDE','ONAYLANDI')) as talebim_var
                    from musaitlik_slotu s
                    where s.danisman_id = ? and s.baslangic > now()
                      and not exists (select 1 from randevu r where r.slot_id = s.id and r.durum in ('ONAYLANDI','TAMAMLANDI'))
                    order by s.baslangic""", k.id(), danisman);
        }
        String sql = """
                select s.id, s.baslangic, s.bitis, s.yer, s.online, d.ad_soyad as danisman,
                       (select count(*) from randevu r where r.slot_id = s.id and r.durum = 'BEKLEMEDE') as bekleyen,
                       (select o.ad_soyad from randevu r join kullanici o on o.id = r.ogrenci_id
                         where r.slot_id = s.id and r.durum in ('ONAYLANDI','TAMAMLANDI') limit 1) as onayli_ogrenci
                from musaitlik_slotu s join kullanici d on d.id = s.danisman_id
                where s.bitis > now() - interval '30 days' %s
                order by s.baslangic""";
        if (k.danisman()) return jdbc.queryForList(sql.formatted("and s.danisman_id = ?"), k.id());
        k.rol("KOORDINATOR", "YONETICI");
        return jdbc.queryForList(sql.formatted(""));
    }

    /** FR-03: danışman slot açar; haftaSayisi > 1 ise her hafta tekrarlanır. Süre/çakışma kuralı BR-09 (DB). */
    @PostMapping("/slotlar")
    public Map<String, Object> slotEkle(@RequestBody SlotIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        if (istek.baslangic() == null || istek.bitis() == null) {
            throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-03: Başlangıç ve bitiş zamanı zorunludur");
        }
        if (bos(istek.yer())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-03: Yer (oda veya online bağlantı) zorunludur");
        OffsetDateTime bas = zaman(istek.baslangic());
        OffsetDateTime bit = zaman(istek.bitis());
        if (!bit.isAfter(bas)) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-03: Bitiş, başlangıçtan sonra olmalıdır");
        if (bas.isBefore(OffsetDateTime.now())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-03: Geçmiş bir zamana slot açılamaz");
        int hafta = istek.haftaSayisi() == null ? 1 : istek.haftaSayisi();
        if (hafta < 1 || hafta > 16) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-03: Tekrar sayısı 1 ile 16 hafta arasında olmalıdır");

        List<Integer> idler = new ArrayList<>();
        for (int i = 0; i < hafta; i++) {
            Integer id = jdbc.queryForObject("""
                    insert into musaitlik_slotu(danisman_id, baslangic, bitis, yer, online)
                    values (?, ?, ?, ?, ?) returning id""", Integer.class,
                    k.id(), bas.plusWeeks(i), bit.plusWeeks(i), istek.yer().trim(), Boolean.TRUE.equals(istek.online()));
            idler.add(id);
            olaylar.denetim(k.id(), "SLOT_EKLE", "musaitlik_slotu", id);
        }
        return Map.of("slotlar", idler);
    }

    @DeleteMapping("/slotlar/{id}")
    public Map<String, Object> slotSil(@PathVariable int id, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        Integer sahibi = tekDeger("select danisman_id from musaitlik_slotu where id = ?", id);
        if (sahibi == null) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Slot bulunamadı");
        if (sahibi != k.id()) throw Kimlik.yasak();
        Integer talep = jdbc.queryForObject("select count(*) from randevu where slot_id = ?", Integer.class, id);
        if (talep > 0) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-03: Talep almış bir slot silinemez; randevuyu iptal edin");
        jdbc.update("delete from musaitlik_slotu where id = ?", id);
        olaylar.denetim(k.id(), "SLOT_SIL", "musaitlik_slotu", id);
        return Map.of("silindi", id);
    }

    // ---------------------------------------------------------------- randevular

    /** FR-09: geçmiş ve gelecek görüşmeler; tarih aralığı ve duruma göre filtre. Öğrenci sadece kendisini görür. */
    @GetMapping("/randevular")
    // salt-okunur değil: erişim audit_log'a yazılır (NFR-03)
    public List<Map<String, Object>> randevular(@RequestParam(required = false) String durum,
                                                @RequestParam(required = false) LocalDate baslangic,
                                                @RequestParam(required = false) LocalDate bitis,
                                                HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        StringBuilder sql = new StringBuilder("""
                select r.id, r.konu, r.aciklama, r.durum::text as durum, r.red_gerekcesi, r.iptal_gerekcesi, r.olusturma,
                       s.id as slot_id, s.baslangic, s.bitis, s.yer, s.online,
                       o.ad_soyad as ogrenci, o.ogrenci_no, d.ad_soyad as danisman,
                       n.id as not_id, n.metin as not_metin
                from randevu r
                join musaitlik_slotu s on s.id = r.slot_id
                join kullanici o on o.id = r.ogrenci_id
                join kullanici d on d.id = s.danisman_id
                left join gorusme_notu n on n.randevu_id = r.id
                where 1 = 1""");
        List<Object> p = new ArrayList<>();
        if (k.ogrenci()) { sql.append(" and r.ogrenci_id = ?"); p.add(k.id()); }
        else if (k.danisman()) { sql.append(" and s.danisman_id = ?"); p.add(k.id()); }
        else k.rol("KOORDINATOR", "YONETICI");
        if (!bos(durum)) { sql.append(" and r.durum::text = ?"); p.add(durum.trim().toUpperCase()); }
        if (baslangic != null) { sql.append(" and s.baslangic >= ?"); p.add(baslangic.atStartOfDay(SAAT_DILIMI).toOffsetDateTime()); }
        if (bitis != null) { sql.append(" and s.baslangic < ?"); p.add(bitis.plusDays(1).atStartOfDay(SAAT_DILIMI).toOffsetDateTime()); }
        sql.append(" order by s.baslangic desc, r.id desc");

        List<Map<String, Object>> liste = jdbc.queryForList(sql.toString(), p.toArray());
        for (Map<String, Object> r : liste) {
            Object notId = r.get("not_id");
            r.put("aksiyonlar", notId == null ? List.of() : jdbc.queryForList(
                    "select id, aciklama, son_tarih, tamamlandi from aksiyon_maddesi where not_id = ? order by id", notId));
        }
        if (!liste.isEmpty()) {
            olaylar.denetim(k.id(), "RANDEVU_LISTELE", "randevu", null);   // NFR-03: erişimler loglanır
        }
        return liste;
    }

    /** FR-05: öğrenci talep oluşturur. BR-02 (24 saat) ve BR-05 (en fazla 2 bekleyen) DB trigger'ındadır. */
    @PostMapping("/randevular")
    public Map<String, Object> talepOlustur(@RequestBody TalepIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("OGRENCI");
        if (bos(istek.konu())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-05: Konu alanı zorunludur");
        if (istek.konu().trim().length() > 150) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-05: Konu en fazla 150 karakter olabilir");
        if (istek.slotId() == null) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-05: Slot seçilmelidir");

        Integer slotDanismani = tekDeger("select danisman_id from musaitlik_slotu where id = ?", istek.slotId());
        if (slotDanismani == null) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Slot bulunamadı");
        if (!slotDanismani.equals(danismani(k.id()))) {
            throw Kimlik.hata(HttpStatus.FORBIDDEN, "FR-04: Sadece kendi danışmanınızın slotlarına talep oluşturabilirsiniz");
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists (select 1 from randevu where slot_id = ? and durum in ('ONAYLANDI','TAMAMLANDI'))""",
                Boolean.class, istek.slotId()))) {
            throw Kimlik.hata(HttpStatus.CONFLICT, "FR-04: Bu slot dolu");
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists (select 1 from randevu where slot_id = ? and ogrenci_id = ? and durum = 'BEKLEMEDE')""",
                Boolean.class, istek.slotId(), k.id()))) {
            throw Kimlik.hata(HttpStatus.CONFLICT, "FR-05: Bu slot için zaten bekleyen bir talebiniz var");
        }
        Integer id = jdbc.queryForObject("""
                insert into randevu(slot_id, ogrenci_id, konu, aciklama) values (?, ?, ?, ?) returning id""",
                Integer.class, istek.slotId(), k.id(), istek.konu().trim(), bos(istek.aciklama()) ? null : istek.aciklama().trim());
        olaylar.bildir(slotDanismani, "RANDEVU_TALEBI", "Yeni randevu talebi: \"" + istek.konu().trim() + "\" (" + k.adSoyad() + ")");
        olaylar.denetim(k.id(), "RANDEVU_TALEP", "randevu", id);
        return Map.of("id", id, "durum", "BEKLEMEDE");
    }

    /** FR-06: danışman onaylar; aynı slottaki diğer bekleyen talepler BR-04 trigger'ı ile reddedilir. */
    @PostMapping("/randevular/{id}/onayla")
    public Map<String, Object> onayla(@PathVariable int id, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        Map<String, Object> r = randevu(id);
        if (danismanId(r) != k.id()) throw Kimlik.yasak();
        if (!"BEKLEMEDE".equals(r.get("durum"))) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-06: Sadece bekleyen talepler onaylanabilir");
        jdbc.update("update randevu set durum = 'ONAYLANDI' where id = ?", id);
        olaylar.denetim(k.id(), "RANDEVU_ONAY", "randevu", id);
        return Map.of("id", id, "durum", "ONAYLANDI");
    }

    @PostMapping("/randevular/{id}/reddet")
    public Map<String, Object> reddet(@PathVariable int id, @RequestBody(required = false) GerekceIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        Map<String, Object> r = randevu(id);
        if (danismanId(r) != k.id()) throw Kimlik.yasak();
        if (istek == null || bos(istek.gerekce())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-06: Red gerekçesi zorunludur");
        if (!"BEKLEMEDE".equals(r.get("durum"))) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-06: Sadece bekleyen talepler reddedilebilir");
        jdbc.update("update randevu set durum = 'REDDEDILDI', red_gerekcesi = ? where id = ?", istek.gerekce().trim(), id);
        olaylar.denetim(k.id(), "RANDEVU_RED", "randevu", id);
        return Map.of("id", id, "durum", "REDDEDILDI");
    }

    /** FR-07: iptal. Öğrenci onaylı görüşmeye 2 saatten az kala iptal edemez (BR-03); danışman her zaman edebilir. */
    @PostMapping("/randevular/{id}/iptal")
    public Map<String, Object> iptal(@PathVariable int id, @RequestBody(required = false) GerekceIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        Map<String, Object> r = randevu(id);
        boolean ogrenciKendisi = k.ogrenci() && ogrenciId(r) == k.id();
        boolean danismanKendisi = k.danisman() && danismanId(r) == k.id();
        if (!ogrenciKendisi && !danismanKendisi) throw Kimlik.yasak();
        if (istek == null || bos(istek.gerekce())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-07: İptal gerekçesi zorunludur");
        String durum = (String) r.get("durum");
        if (!"BEKLEMEDE".equals(durum) && !"ONAYLANDI".equals(durum)) {
            throw Kimlik.hata(HttpStatus.CONFLICT, "FR-07: Sadece bekleyen veya onaylı randevular iptal edilebilir");
        }
        if (ogrenciKendisi && "ONAYLANDI".equals(durum) && Boolean.TRUE.equals(r.get("iki_saatten_az"))) {
            throw Kimlik.hata(HttpStatus.CONFLICT, "BR-03: Görüşmeye 2 saatten az kala öğrenci randevuyu iptal edemez");
        }
        jdbc.update("update randevu set durum = 'IPTAL', iptal_gerekcesi = ? where id = ?", istek.gerekce().trim(), id);
        if (ogrenciKendisi) {   // öğrenciye trigger bildirim gönderir; karşı taraf danışman
            olaylar.bildir(danismanId(r), "RANDEVU_IPTAL",
                    "\"" + r.get("konu") + "\" randevusu öğrenci tarafından iptal edildi: " + istek.gerekce().trim());
        }
        olaylar.denetim(k.id(), "RANDEVU_IPTAL", "randevu", id);
        return Map.of("id", id, "durum", "IPTAL");
    }

    /** Danışman görüşmeyi yapıldı (TAMAMLANDI) veya öğrenci gelmedi (GELMEDI) olarak kapatır. */
    @PostMapping("/randevular/{id}/sonuc")
    public Map<String, Object> sonuc(@PathVariable int id, @RequestParam(defaultValue = "TAMAMLANDI") String durum, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        Map<String, Object> r = randevu(id);
        if (danismanId(r) != k.id()) throw Kimlik.yasak();
        if (!"TAMAMLANDI".equals(durum) && !"GELMEDI".equals(durum)) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "Geçersiz sonuç");
        if (!"ONAYLANDI".equals(r.get("durum"))) throw Kimlik.hata(HttpStatus.CONFLICT, "Sadece onaylı randevular sonuçlandırılabilir");
        jdbc.update("update randevu set durum = ?::randevu_durum where id = ?", durum, id);
        olaylar.denetim(k.id(), "RANDEVU_" + durum, "randevu", id);
        return Map.of("id", id, "durum", durum);
    }

    /** FR-08: sadece TAMAMLANDI randevuya, görüşmeden sonra 48 saat içinde (BR-08) not ve aksiyon maddeleri. */
    @PostMapping("/randevular/{id}/not")
    public Map<String, Object> notEkle(@PathVariable int id, @RequestBody NotIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");   // BR-08: öğrenci not giremez/düzenleyemez
        Map<String, Object> r = randevu(id);
        if (danismanId(r) != k.id()) throw Kimlik.yasak();
        if (!"TAMAMLANDI".equals(r.get("durum"))) {
            throw Kimlik.hata(HttpStatus.CONFLICT, "FR-08: Not sadece 'Tamamlandı' durumundaki randevuya girilebilir");
        }
        if (Boolean.TRUE.equals(r.get("not_suresi_gecti"))) {
            throw Kimlik.hata(HttpStatus.CONFLICT, "BR-08: Görüşme notu görüşmeden sonra en geç 48 saat içinde girilmelidir");
        }
        if (bos(istek.metin())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-08: Not metni zorunludur");
        Integer notId = jdbc.queryForObject("insert into gorusme_notu(randevu_id, metin) values (?, ?) returning id",
                Integer.class, id, istek.metin().trim());
        int aksiyon = 0;
        if (istek.aksiyonlar() != null) {
            for (AksiyonIstegi a : istek.aksiyonlar()) {
                if (a == null || bos(a.aciklama())) continue;
                jdbc.update("insert into aksiyon_maddesi(not_id, aciklama, son_tarih) values (?, ?, ?)",
                        notId, a.aciklama().trim(), a.sonTarih());
                aksiyon++;
            }
        }
        olaylar.bildir(ogrenciId(r), "GORUSME_NOTU", "\"" + r.get("konu") + "\" görüşmesine not eklendi (" + aksiyon + " aksiyon maddesi)");
        olaylar.denetim(k.id(), "NOT_EKLE", "gorusme_notu", notId);
        return Map.of("notId", notId, "aksiyonSayisi", aksiyon);
    }

    /** Aksiyon maddesi tamamlandı: ilgili öğrenci veya danışman işaretleyebilir. */
    @PostMapping("/aksiyonlar/{id}/tamamla")
    public Map<String, Object> aksiyonTamamla(@PathVariable int id, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        List<Map<String, Object>> l = jdbc.queryForList("""
                select r.ogrenci_id, s.danisman_id from aksiyon_maddesi a
                join gorusme_notu n on n.id = a.not_id join randevu r on r.id = n.randevu_id
                join musaitlik_slotu s on s.id = r.slot_id where a.id = ?""", id);
        if (l.isEmpty()) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Aksiyon maddesi bulunamadı");
        boolean yetkili = (k.ogrenci() && ((Number) l.get(0).get("ogrenci_id")).intValue() == k.id())
                || (k.danisman() && ((Number) l.get(0).get("danisman_id")).intValue() == k.id());
        if (!yetkili) throw Kimlik.yasak();
        jdbc.update("update aksiyon_maddesi set tamamlandi = true where id = ?", id);
        olaylar.denetim(k.id(), "AKSIYON_TAMAMLA", "aksiyon_maddesi", id);
        return Map.of("id", id, "tamamlandi", true);
    }

    // ---------------------------------------------------------------- yardımcılar

    private Map<String, Object> randevu(int id) {
        List<Map<String, Object>> l = jdbc.queryForList("""
                select r.id, r.ogrenci_id, r.konu, r.durum::text as durum, s.danisman_id,
                       s.baslangic < now() + interval '2 hours' as iki_saatten_az,
                       now() > s.bitis + interval '48 hours' as not_suresi_gecti
                from randevu r join musaitlik_slotu s on s.id = r.slot_id where r.id = ?""", id);
        if (l.isEmpty()) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Randevu bulunamadı");
        return l.get(0);
    }

    private static int danismanId(Map<String, Object> r) { return ((Number) r.get("danisman_id")).intValue(); }
    private static int ogrenciId(Map<String, Object> r) { return ((Number) r.get("ogrenci_id")).intValue(); }

    /** Öğrencinin aktif danışmanı (FR-15, BR-01). */
    public Integer danismani(int ogrenciId) {
        return tekDeger("select danisman_id from danisman_atamasi where ogrenci_id = ? and aktif order by id desc limit 1", ogrenciId);
    }

    private Integer tekDeger(String sql, Object... p) {
        List<Integer> l = jdbc.queryForList(sql, Integer.class, p);
        return l.isEmpty() ? null : l.get(0);
    }

    static OffsetDateTime zaman(LocalDateTime t) {
        return t.atZone(SAAT_DILIMI).toOffsetDateTime();
    }

    static boolean bos(String s) {
        return s == null || s.isBlank();
    }
}
