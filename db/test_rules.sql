-- Her iş kuralını ihlal eden bir kayıt denenir; beklenen sonuç: HATA (ERROR)
SET search_path TO odg;
\set ON_ERROR_STOP off
\echo '--- BR-09: 10 dakikalik slot (red beklenir)'
INSERT INTO musaitlik_slotu(danisman_id, baslangic, bitis, yer) VALUES (1, now()+interval '5 day', now()+interval '5 day 10 min', 'X');
\echo '--- BR-09: cakisan slot (red beklenir)'
INSERT INTO musaitlik_slotu(danisman_id, baslangic, bitis, yer) VALUES (1, date_trunc('day', now()) + interval '3 day 10 hour 15 min', date_trunc('day', now()) + interval '3 day 10 hour 45 min', 'X');
\echo '--- BR-01: ikinci aktif danisman (red beklenir)'
INSERT INTO danisman_atamasi(ogrenci_id, danisman_id, donem) VALUES (3, 1, '2026-GUZ');
\echo '--- BR-04: ayni slota ikinci onay (red beklenir)'
UPDATE randevu SET durum='BEKLEMEDE', red_gerekcesi=NULL WHERE id=2;
UPDATE randevu SET durum='ONAYLANDI' WHERE id=2;
\echo '--- BR-06: ucuncu ekip uyesi (red beklenir)'
INSERT INTO proje_uyesi VALUES (1,5);
\echo '--- BR-02: 24 saatten az kalan slota talep (red beklenir)'
INSERT INTO musaitlik_slotu(danisman_id, baslangic, bitis, yer) VALUES (1, now()+interval '2 hour', now()+interval '2 hour 30 min', 'Y');
INSERT INTO randevu(slot_id, ogrenci_id, konu) VALUES (currval('musaitlik_slotu_id_seq'), 5, 'Acil');
\echo '--- BR-05: ucuncu bekleyen talep (red beklenir)'
INSERT INTO randevu(slot_id, ogrenci_id, konu) VALUES (3, 5, 'Talep 2');
INSERT INTO randevu(slot_id, ogrenci_id, konu) VALUES (3, 5, 'Talep 3');
\echo '--- FR-01: kurum disi e-posta (red beklenir)'
INSERT INTO kullanici(email, sifre_hash, ad_soyad, rol) VALUES ('x@gmail.com','h','X','DANISMAN');
\echo '--- FR-12: .exe dosya (red beklenir)'
INSERT INTO teslim(asama_id, yukleyen_id, dosya_adi, dosya_boyut) VALUES (3, 3, 'virus.exe', 100);
\echo '--- Sonuc kontrolleri'
SELECT id, slot_id, ogrenci_id, durum, red_gerekcesi FROM randevu ORDER BY id;
SELECT asama_id, dosya_adi, gec FROM teslim ORDER BY id;
SELECT * FROM v_proje_ilerleme;
