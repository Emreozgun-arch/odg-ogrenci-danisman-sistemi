package com.maltepe.odg.web;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hataları tek biçimde döner: {"hata": "..."}.
 * Veritabanı trigger ve kısıt ihlalleri iş kuralı numarasıyla (BR-xx) okunur bir mesaja çevrilir.
 */
@RestControllerAdvice
public class HataYonetici {

    private static final Map<String, String> KISITLAR = new LinkedHashMap<>();
    static {
        KISITLAR.put("ex_slot_cakisma", "BR-09: Aynı danışmanın slotları çakışamaz");
        KISITLAR.put("ck_slot_sure", "BR-09: Slot süresi 15 ile 60 dakika arasında olmalıdır");
        KISITLAR.put("ux_slot_tek_onay", "BR-04: Bu slot için zaten onaylı bir randevu var");
        KISITLAR.put("ux_tek_aktif_danisman", "BR-01: Öğrencinin bu dönemde zaten aktif bir danışmanı var");
        KISITLAR.put("proje_donem_baslik_key", "FR-10: Bu dönemde aynı başlıkta bir proje zaten var");
        KISITLAR.put("teslim_dosya_adi_check", "FR-12: Sadece pdf, docx veya zip dosyası yüklenebilir");
        KISITLAR.put("teslim_dosya_boyut_check", "FR-12: Dosya en fazla 20 MB olabilir");
        KISITLAR.put("randevu_konu_check", "FR-05: Konu alanı zorunludur");
        KISITLAR.put("gorusme_notu_randevu_id_key", "FR-08: Bu görüşme için not zaten girilmiş");
        KISITLAR.put("kullanici_email_check", "FR-01: Sadece @maltepe.edu.tr uzantılı e-postalar kabul edilir");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> durum(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("hata", String.valueOf(e.getReason())));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> veritabani(DataAccessException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("hata", cevir(e)));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> buyukDosya(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of("hata", "FR-12: Dosya en fazla 20 MB olabilir"));
    }

    /** Trigger mesajındaki "BR-xx: ..." kısmını ya da bilinen kısıt adının karşılığını döner. */
    static String cevir(Throwable e) {
        Throwable kok = NestedExceptionUtils.getMostSpecificCause(e);
        String m = kok.getMessage() == null ? "" : kok.getMessage();
        int i = m.indexOf("BR-");
        if (i >= 0) {
            int son = m.indexOf('\n', i);
            return (son < 0 ? m.substring(i) : m.substring(i, son)).trim();
        }
        for (var k : KISITLAR.entrySet()) {
            if (m.contains(k.getKey())) return k.getValue();
        }
        int son = m.indexOf('\n');
        return "Veritabanı kuralı ihlali: " + (son < 0 ? m : m.substring(0, son));
    }
}
