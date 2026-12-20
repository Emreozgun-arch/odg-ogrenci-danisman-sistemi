package com.maltepe.odg.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

import static com.maltepe.odg.web.RandevuController.bos;

/**
 * Proje, ekip, aşama, teslim ve değerlendirme: FR-10..FR-13.
 * BR-06 (en fazla 2 kişi) ve BR-07 (geç teslim) DB trigger'ındadır.
 */
@RestController
@RequestMapping("/api")
@Transactional
public class ProjeController {

    public record ProjeIstegi(String baslik, String aciklama, String ekipArkadasiNo) {}
    public record AsamaIstegi(String baslik, String aciklama, LocalDateTime sonTarih) {}
    public record DegerlendirmeIstegi(String karar, String geriBildirim) {}

    static final long AZAMI_BOYUT = 20L * 1024 * 1024;   // FR-12: 20 MB
    static final Set<String> IZINLI_UZANTILAR = Set.of("pdf", "docx", "zip");

    private final JdbcTemplate jdbc;
    private final Olaylar olaylar;
    private final RandevuController randevular;
    private final Path yuklemeKlasoru;
    private final String donem;

    public ProjeController(JdbcTemplate jdbc, Olaylar olaylar, RandevuController randevular,
                           @Value("${odg.upload-dir}") String yuklemeKlasoru, @Value("${odg.donem}") String donem) {
        this.jdbc = jdbc;
        this.olaylar = olaylar;
        this.randevular = randevular;
        this.yuklemeKlasoru = Path.of(yuklemeKlasoru).toAbsolutePath();
        this.donem = donem;
    }

    /** Öğrenci kendi projelerini, danışman kendi projelerini, koordinatör hepsini görür (FR-02). */
    @GetMapping("/projeler")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> projeler(HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum);
        String sql = """
                select p.id, p.baslik, p.aciklama, p.donem, p.durum, d.ad_soyad as danisman,
                       coalesce(v.ilerleme_yuzde, 0) as ilerleme_yuzde
                from proje p join kullanici d on d.id = p.danisman_id
                left join v_proje_ilerleme v on v.id = p.id
                where %s order by p.id""";
        List<Map<String, Object>> liste;
        if (k.ogrenci()) liste = jdbc.queryForList(sql.formatted(
                "p.id in (select proje_id from proje_uyesi where ogrenci_id = ?)"), k.id());
        else if (k.danisman()) liste = jdbc.queryForList(sql.formatted("p.danisman_id = ?"), k.id());
        else { k.rol("KOORDINATOR", "YONETICI"); liste = jdbc.queryForList(sql.formatted("true")); }

        for (Map<String, Object> p : liste) {
            Object id = p.get("id");
            p.put("uyeler", jdbc.queryForList("""
                    select k.id, k.ad_soyad, k.ogrenci_no from proje_uyesi u join kullanici k on k.id = u.ogrenci_id
                    where u.proje_id = ? order by k.ad_soyad""", id));
            List<Map<String, Object>> asamalar = jdbc.queryForList("""
                    select id, sira, baslik, aciklama, son_tarih, tamamlandi, son_tarih < now() as suresi_gecti
                    from asama where proje_id = ? order by sira""", id);
            for (Map<String, Object> a : asamalar) {
                a.put("teslimler", jdbc.queryForList("""
                        select t.id, t.dosya_adi, t.dosya_boyut, t.teslim_tarihi, t.gec, t.karar::text as karar,
                               t.geri_bildirim, k.ad_soyad as yukleyen
                        from teslim t join kullanici k on k.id = t.yukleyen_id
                        where t.asama_id = ? order by t.teslim_tarihi desc, t.id desc""", a.get("id")));
            }
            p.put("asamalar", asamalar);
        }
        return liste;
    }

    /** FR-10: öğrenci projeyi (isteğe bağlı ekip arkadaşıyla) oluşturur; danışman onayına kadar ONAY_BEKLIYOR. */
    @PostMapping("/projeler")
    public Map<String, Object> projeOlustur(@RequestBody ProjeIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("OGRENCI");
        if (bos(istek.baslik())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-10: Proje başlığı zorunludur");
        if (istek.baslik().trim().length() > 200) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-10: Başlık en fazla 200 karakter olabilir");
        Integer danisman = randevular.danismani(k.id());
        if (danisman == null) {
            throw Kimlik.hata(HttpStatus.CONFLICT, "FR-15: Proje oluşturmak için önce koordinatörün size danışman ataması gerekir");
        }
        if (projesiVar(k.id())) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-10: Bu dönemde zaten bir projeniz var");

        Integer arkadas = null;
        if (!bos(istek.ekipArkadasiNo())) {
            List<Map<String, Object>> l = jdbc.queryForList(
                    "select id from kullanici where ogrenci_no = ? and rol = 'OGRENCI'", istek.ekipArkadasiNo().trim());
            if (l.isEmpty()) throw Kimlik.hata(HttpStatus.NOT_FOUND, "FR-10: Bu numarayla kayıtlı öğrenci bulunamadı");
            arkadas = ((Number) l.get(0).get("id")).intValue();
            if (arkadas == k.id()) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-10: Ekip arkadaşı olarak kendinizi ekleyemezsiniz");
            if (!danisman.equals(randevular.danismani(arkadas))) {
                throw Kimlik.hata(HttpStatus.CONFLICT, "BR-06: Ekip üyeleri aynı danışmana bağlı olmalıdır");
            }
            if (projesiVar(arkadas)) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-10: Ekip arkadaşınızın bu dönemde zaten bir projesi var");
        }
        Integer id = jdbc.queryForObject("""
                insert into proje(baslik, aciklama, donem, danisman_id) values (?, ?, ?, ?) returning id""",
                Integer.class, istek.baslik().trim(), bos(istek.aciklama()) ? null : istek.aciklama().trim(), donem, danisman);
        jdbc.update("insert into proje_uyesi(proje_id, ogrenci_id) values (?, ?)", id, k.id());
        if (arkadas != null) {
            jdbc.update("insert into proje_uyesi(proje_id, ogrenci_id) values (?, ?)", id, arkadas);
            olaylar.bildir(arkadas, "PROJE_EKIP", k.adSoyad() + " sizi \"" + istek.baslik().trim() + "\" projesine ekledi");
        }
        olaylar.bildir(danisman, "PROJE_ONAY_BEKLIYOR", "Onay bekleyen yeni proje: \"" + istek.baslik().trim() + "\"");
        olaylar.denetim(k.id(), "PROJE_OLUSTUR", "proje", id);
        return Map.of("id", id, "durum", "ONAY_BEKLIYOR");
    }

    /** FR-10: danışman onayı ile proje AKTIF olur. */
    @PostMapping("/projeler/{id}/onayla")
    public Map<String, Object> projeOnayla(@PathVariable int id, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        Map<String, Object> p = proje(id);
        if (((Number) p.get("danisman_id")).intValue() != k.id()) throw Kimlik.yasak();
        if (!"ONAY_BEKLIYOR".equals(p.get("durum"))) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-10: Proje onay beklemiyor");
        jdbc.update("update proje set durum = 'AKTIF' where id = ?", id);
        olaylar.bildir(uyeler(id), "PROJE_AKTIF", "\"" + p.get("baslik") + "\" projeniz danışman tarafından onaylandı");
        olaylar.denetim(k.id(), "PROJE_ONAY", "proje", id);
        return Map.of("id", id, "durum", "AKTIF");
    }

    /** FR-11: danışman projeye açıklaması ve son teslim tarihi olan sıralı bir görev (aşama) atar. */
    @PostMapping("/projeler/{id}/asamalar")
    public Map<String, Object> asamaEkle(@PathVariable int id, @RequestBody AsamaIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        Map<String, Object> p = proje(id);
        if (((Number) p.get("danisman_id")).intValue() != k.id()) throw Kimlik.yasak();
        if (!"AKTIF".equals(p.get("durum"))) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-11: Aşama sadece aktif projeye eklenebilir");
        if (bos(istek.baslik())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-11: Aşama başlığı zorunludur");
        if (bos(istek.aciklama())) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-11: Görev açıklaması zorunludur");
        if (istek.aciklama().trim().length() > 1000) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-11: Açıklama en fazla 1000 karakter olabilir");
        if (istek.sonTarih() == null) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-11: Son teslim tarihi zorunludur");
        Integer asamaId = jdbc.queryForObject("""
                insert into asama(proje_id, sira, baslik, aciklama, son_tarih)
                values (?, (select coalesce(max(sira), 0) + 1 from asama where proje_id = ?), ?, ?, ?) returning id""",
                Integer.class, id, id, istek.baslik().trim(), istek.aciklama().trim(), RandevuController.zaman(istek.sonTarih()));
        olaylar.bildir(uyeler(id), "ASAMA_EKLENDI", "Yeni aşama: \"" + istek.baslik().trim() + "\"");
        olaylar.denetim(k.id(), "ASAMA_EKLE", "asama", asamaId);
        return Map.of("id", asamaId);
    }

    /**
     * FR-12: ekip üyesi dosya yükler (pdf/docx/zip, en fazla 20 MB). Geç teslim BR-07 trigger'ı ile işaretlenir.
     * Teslim edilmiş bir aşamaya yeni dosya, ancak danışman REVIZYON kararı verirse yüklenebilir.
     */
    @PostMapping(value = "/asamalar/{id}/teslim", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> teslimEt(@PathVariable int id, @RequestParam("dosya") MultipartFile dosya, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("OGRENCI");
        Map<String, Object> a = asama(id);
        int projeId = ((Number) a.get("proje_id")).intValue();
        if (!uyeler(projeId).contains(k.id())) throw Kimlik.yasak();
        if (!"AKTIF".equals(a.get("proje_durum"))) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-12: Teslim sadece aktif projede yapılabilir");
        if (dosya == null || dosya.isEmpty()) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-12: Dosya seçilmelidir");
        String ad = Path.of(Objects.requireNonNullElse(dosya.getOriginalFilename(), "dosya")).getFileName().toString();
        String uzanti = ad.contains(".") ? ad.substring(ad.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!IZINLI_UZANTILAR.contains(uzanti)) throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-12: Sadece pdf, docx veya zip dosyası yüklenebilir");
        if (dosya.getSize() > AZAMI_BOYUT) throw Kimlik.hata(HttpStatus.PAYLOAD_TOO_LARGE, "FR-12: Dosya en fazla 20 MB olabilir");

        List<String> sonKarar = jdbc.queryForList("""
                select karar::text from teslim where asama_id = ? order by teslim_tarihi desc, id desc limit 1""", String.class, id);
        if (!sonKarar.isEmpty() && !"REVIZYON".equals(sonKarar.get(0))) {
            throw Kimlik.hata(HttpStatus.CONFLICT,
                    "FR-12: Bu aşama zaten teslim edildi; yeni dosya ancak danışman revizyon isterse yüklenebilir");
        }
        Map<String, Object> t = jdbc.queryForMap("""
                insert into teslim(asama_id, yukleyen_id, dosya_adi, dosya_boyut, teslim_tarihi)
                values (?, ?, ?, ?, now()) returning id, gec""", id, k.id(), ad, (int) dosya.getSize());
        int teslimId = ((Number) t.get("id")).intValue();
        try {
            Files.createDirectories(yuklemeKlasoru);
            dosya.transferTo(yuklemeKlasoru.resolve("teslim-" + teslimId + "-" + guvenliAd(ad)));
        } catch (IOException e) {
            throw new UncheckedIOException("Dosya kaydedilemedi", e);   // transaction geri alınır
        }
        boolean gec = Boolean.TRUE.equals(t.get("gec"));
        olaylar.bildir(((Number) a.get("danisman_id")).intValue(), "TESLIM",
                "\"" + a.get("baslik") + "\" aşamasına teslim: " + ad + (gec ? " (GEÇ)" : ""));
        olaylar.denetim(k.id(), "TESLIM", "teslim", teslimId);
        return Map.of("id", teslimId, "gec", gec);
    }

    /** Teslim edilen dosyayı indirir: sadece ekip üyeleri, projenin danışmanı ve koordinatör. */
    @GetMapping("/teslimler/{id}/dosya")
    // salt-okunur değil: erişim audit_log'a yazılır (NFR-03)
    public ResponseEntity<Resource> dosyaIndir(@PathVariable int id, HttpSession oturum) throws IOException {
        Kimlik k = Kimlik.gerekli(oturum);
        Map<String, Object> t = teslim(id);
        teslimeErisimVar(k, t);
        Path yol = yuklemeKlasoru.resolve("teslim-" + id + "-" + guvenliAd((String) t.get("dosya_adi")));
        if (!Files.exists(yol)) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Dosya bulunamadı (örnek veride dosya içeriği yoktur)");
        olaylar.denetim(k.id(), "DOSYA_INDIR", "teslim", id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename((String) t.get("dosya_adi"), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(Files.size(yol))
                .body(new FileSystemResource(yol));
    }

    /** FR-13: danışman KABUL veya REVIZYON kararı verir; REVIZYON aşamayı yeniden teslime açar, KABUL aşamayı tamamlar. */
    @PostMapping("/teslimler/{id}/degerlendir")
    public Map<String, Object> degerlendir(@PathVariable int id, @RequestBody DegerlendirmeIstegi istek, HttpSession oturum) {
        Kimlik k = Kimlik.gerekli(oturum).rol("DANISMAN");
        Map<String, Object> t = teslim(id);
        if (((Number) t.get("danisman_id")).intValue() != k.id()) throw Kimlik.yasak();
        String karar = istek.karar() == null ? "" : istek.karar().trim().toUpperCase();
        if (!karar.equals("KABUL") && !karar.equals("REVIZYON")) {
            throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-13: Karar KABUL veya REVIZYON olmalıdır");
        }
        if (karar.equals("REVIZYON") && bos(istek.geriBildirim())) {
            throw Kimlik.hata(HttpStatus.BAD_REQUEST, "FR-13: Revizyon isteğinde geri bildirim zorunludur");
        }
        if (!"INCELENIYOR".equals(t.get("karar"))) throw Kimlik.hata(HttpStatus.CONFLICT, "FR-13: Bu teslim zaten değerlendirildi");
        jdbc.update("update teslim set karar = ?::teslim_karar, geri_bildirim = ? where id = ?",
                karar, bos(istek.geriBildirim()) ? null : istek.geriBildirim().trim(), id);
        if (karar.equals("KABUL")) jdbc.update("update asama set tamamlandi = true where id = ?", t.get("asama_id"));
        int projeId = ((Number) t.get("proje_id")).intValue();
        olaylar.bildir(uyeler(projeId), "TESLIM_" + karar, "\"" + t.get("asama_baslik") + "\" teslimi: "
                + (karar.equals("KABUL") ? "kabul edildi" : "revizyon istendi")
                + (bos(istek.geriBildirim()) ? "" : " — " + istek.geriBildirim().trim()));
        olaylar.denetim(k.id(), "TESLIM_" + karar, "teslim", id);
        return Map.of("id", id, "karar", karar);
    }

    // ---------------------------------------------------------------- yardımcılar

    private boolean projesiVar(int ogrenciId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists (select 1 from proje_uyesi u join proje p on p.id = u.proje_id
                               where u.ogrenci_id = ? and p.donem = ? and p.durum <> 'IPTAL')""",
                Boolean.class, ogrenciId, donem));
    }

    private List<Integer> uyeler(int projeId) {
        return jdbc.queryForList("select ogrenci_id from proje_uyesi where proje_id = ?", Integer.class, projeId);
    }

    private Map<String, Object> proje(int id) {
        List<Map<String, Object>> l = jdbc.queryForList("select id, baslik, durum, danisman_id from proje where id = ?", id);
        if (l.isEmpty()) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Proje bulunamadı");
        return l.get(0);
    }

    private Map<String, Object> asama(int id) {
        List<Map<String, Object>> l = jdbc.queryForList("""
                select a.id, a.baslik, a.proje_id, p.durum as proje_durum, p.danisman_id
                from asama a join proje p on p.id = a.proje_id where a.id = ?""", id);
        if (l.isEmpty()) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Aşama bulunamadı");
        return l.get(0);
    }

    private Map<String, Object> teslim(int id) {
        List<Map<String, Object>> l = jdbc.queryForList("""
                select t.id, t.dosya_adi, t.karar::text as karar, t.asama_id, a.baslik as asama_baslik,
                       a.proje_id, p.danisman_id
                from teslim t join asama a on a.id = t.asama_id join proje p on p.id = a.proje_id where t.id = ?""", id);
        if (l.isEmpty()) throw Kimlik.hata(HttpStatus.NOT_FOUND, "Teslim bulunamadı");
        return l.get(0);
    }

    private void teslimeErisimVar(Kimlik k, Map<String, Object> t) {
        if (k.koordinator()) return;
        if (k.danisman() && ((Number) t.get("danisman_id")).intValue() == k.id()) return;
        if (k.ogrenci() && uyeler(((Number) t.get("proje_id")).intValue()).contains(k.id())) return;
        throw Kimlik.yasak();
    }

    private static String guvenliAd(String ad) {
        return ad.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
