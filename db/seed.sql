SET search_path TO odg;
INSERT INTO kullanici(email, sifre_hash, ad_soyad, rol, ogrenci_no, bolum) VALUES
 ('emreolca@maltepe.edu.tr',   '$2b$12$ornekHashDanisman', 'Emre Olca',          'DANISMAN',    NULL,        'Yazılım Mühendisliği'),
 ('koordinator@maltepe.edu.tr','$2b$12$ornekHashKoord',    'Bölüm Koordinatörü', 'KOORDINATOR', NULL,        'Yazılım Mühendisliği'),
 ('ogrenci1@maltepe.edu.tr',   '$2b$12$ornekHashOgr1',     'Ali Yılmaz',         'OGRENCI',     '230706001', 'Yazılım Mühendisliği'),
 ('ogrenci2@maltepe.edu.tr',   '$2b$12$ornekHashOgr2',     'Ayşe Demir',         'OGRENCI',     '230706002', 'Yazılım Mühendisliği'),
 ('ogrenci3@maltepe.edu.tr',   '$2b$12$ornekHashOgr3',     'Mehmet Kaya',        'OGRENCI',     '230706003', 'Yazılım Mühendisliği');

INSERT INTO danisman_atamasi(ogrenci_id, danisman_id, donem) VALUES (3,1,'2026-GUZ'),(4,1,'2026-GUZ'),(5,1,'2026-GUZ');

INSERT INTO musaitlik_slotu(danisman_id, baslangic, bitis, yer, online) VALUES
 (1, date_trunc('day', now()) + interval '3 day 10 hour', date_trunc('day', now()) + interval '3 day 10 hour 30 min', 'B Blok 312', false),
 (1, date_trunc('day', now()) + interval '3 day 11 hour', date_trunc('day', now()) + interval '3 day 11 hour 30 min', 'Teams',      true),
 (1, date_trunc('day', now()) + interval '4 day 14 hour', date_trunc('day', now()) + interval '4 day 15 hour',        'B Blok 312', false);

INSERT INTO randevu(slot_id, ogrenci_id, konu, aciklama) VALUES
 (1, 3, 'Proje konusu belirleme',            'İki konu önerim var.'),
 (1, 4, 'Gereksinim analizi geri bildirimi', NULL),
 (2, 5, 'UML diyagramları',                  'Sınıf diyagramını konuşmak istiyorum.');
UPDATE randevu SET durum = 'ONAYLANDI' WHERE id = 1;   -- id=2 otomatik REDDEDILDI olur (BR-04)

INSERT INTO proje(baslik, aciklama, donem, danisman_id, durum) VALUES
 ('Öğrenci-Danışman Görüşme ve Proje Takip Sistemi', 'SE 342 dönem projesi', '2026-GUZ', 1, 'AKTIF');
INSERT INTO proje_uyesi VALUES (1,3),(1,4);
INSERT INTO asama(proje_id, sira, baslik, son_tarih, tamamlandi) VALUES
 (1,1,'Gereksinim Analizi','2026-10-20 23:59+03', true),
 (1,2,'UML Diyagramları',  '2026-11-04 23:59+03', true),
 (1,3,'Veritabanı',        '2026-11-10 23:59+03', false),
 (1,4,'Uygulama ve Test',  '2026-12-25 23:59+03', false);
INSERT INTO teslim(asama_id, yukleyen_id, dosya_adi, dosya_boyut, teslim_tarihi) VALUES
 (1, 3, 'gereksinim_analizi.pdf', 524288,  '2026-10-20 22:00+03'),
 (2, 3, 'uml_diyagramlari.zip',  2097152, '2026-11-05 10:00+03');   -- geç teslim (BR-07)

INSERT INTO gorusme_notu(randevu_id, metin) VALUES (1, 'Proje konusu olarak ODG sistemi seçildi.');
INSERT INTO aksiyon_maddesi(not_id, aciklama, son_tarih) VALUES (1, 'Gereksinimleri JIRA Backlog''a gir', '2026-10-20');
