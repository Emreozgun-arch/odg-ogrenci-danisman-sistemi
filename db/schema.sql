-- Öğrenci–Danışman Görüşme ve Proje Takip Sistemi (ODG) — PostgreSQL 16 şeması
DROP SCHEMA IF EXISTS odg CASCADE;
CREATE SCHEMA odg;
SET search_path TO odg;
CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA odg;

CREATE TYPE kullanici_rol   AS ENUM ('OGRENCI','DANISMAN','KOORDINATOR','YONETICI');
CREATE TYPE randevu_durum   AS ENUM ('BEKLEMEDE','ONAYLANDI','REDDEDILDI','IPTAL','TAMAMLANDI','GELMEDI');
CREATE TYPE teslim_karar    AS ENUM ('INCELENIYOR','KABUL','REVIZYON');

CREATE TABLE kullanici (
  id              SERIAL PRIMARY KEY,
  email           VARCHAR(120) NOT NULL UNIQUE CHECK (email LIKE '%@maltepe.edu.tr'),   -- FR-01
  sifre_hash      VARCHAR(100) NOT NULL,                                                -- NFR-02 (bcrypt)
  ad_soyad        VARCHAR(100) NOT NULL,
  rol             kullanici_rol NOT NULL,                                               -- FR-02
  ogrenci_no      VARCHAR(20) UNIQUE,
  bolum           VARCHAR(80),
  hatali_giris    SMALLINT NOT NULL DEFAULT 0,
  kilit_bitis     TIMESTAMPTZ,
  olusturma       TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (rol <> 'OGRENCI' OR ogrenci_no IS NOT NULL)
);

CREATE TABLE danisman_atamasi (                                                         -- FR-15
  id           SERIAL PRIMARY KEY,
  ogrenci_id   INT NOT NULL REFERENCES kullanici(id),
  danisman_id  INT NOT NULL REFERENCES kullanici(id),
  donem        VARCHAR(12) NOT NULL,          -- örn. 2026-GUZ
  aktif        BOOLEAN NOT NULL DEFAULT true
);
-- BR-01: dönemde tek aktif danışman
CREATE UNIQUE INDEX ux_tek_aktif_danisman ON danisman_atamasi(ogrenci_id, donem) WHERE aktif;

CREATE TABLE musaitlik_slotu (                                                          -- FR-03
  id           SERIAL PRIMARY KEY,
  danisman_id  INT NOT NULL REFERENCES kullanici(id),
  baslangic    TIMESTAMPTZ NOT NULL,
  bitis        TIMESTAMPTZ NOT NULL,
  yer          VARCHAR(150) NOT NULL,
  online       BOOLEAN NOT NULL DEFAULT false,
  -- BR-09: 15-60 dakika
  CONSTRAINT ck_slot_sure CHECK (bitis - baslangic BETWEEN interval '15 min' AND interval '60 min'),
  -- BR-09: aynı danışmanın slotları çakışamaz
  CONSTRAINT ex_slot_cakisma EXCLUDE USING gist (danisman_id WITH =, tstzrange(baslangic, bitis) WITH &&)
);

CREATE TABLE randevu (                                                                  -- FR-05..07
  id              SERIAL PRIMARY KEY,
  slot_id         INT NOT NULL REFERENCES musaitlik_slotu(id),
  ogrenci_id      INT NOT NULL REFERENCES kullanici(id),
  konu            VARCHAR(150) NOT NULL CHECK (length(trim(konu)) > 0),
  aciklama        TEXT,
  durum           randevu_durum NOT NULL DEFAULT 'BEKLEMEDE',
  red_gerekcesi   TEXT,
  iptal_gerekcesi TEXT,
  olusturma       TIMESTAMPTZ NOT NULL DEFAULT now(),
  guncelleme      TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (durum <> 'REDDEDILDI' OR red_gerekcesi IS NOT NULL),                           -- FR-06
  CHECK (durum <> 'IPTAL' OR iptal_gerekcesi IS NOT NULL)                               -- FR-07
);
-- BR-04: slot başına tek onaylı randevu
CREATE UNIQUE INDEX ux_slot_tek_onay ON randevu(slot_id) WHERE durum IN ('ONAYLANDI','TAMAMLANDI');

CREATE TABLE gorusme_notu (                                                             -- FR-08
  id          SERIAL PRIMARY KEY,
  randevu_id  INT NOT NULL UNIQUE REFERENCES randevu(id),
  metin       TEXT NOT NULL,
  olusturma   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE aksiyon_maddesi (
  id          SERIAL PRIMARY KEY,
  not_id      INT NOT NULL REFERENCES gorusme_notu(id) ON DELETE CASCADE,
  aciklama    TEXT NOT NULL,
  son_tarih   DATE,
  tamamlandi  BOOLEAN NOT NULL DEFAULT false
);

CREATE TABLE proje (                                                                    -- FR-10
  id           SERIAL PRIMARY KEY,
  baslik       VARCHAR(200) NOT NULL,
  aciklama     TEXT,
  donem        VARCHAR(12) NOT NULL,
  danisman_id  INT NOT NULL REFERENCES kullanici(id),
  durum        VARCHAR(20) NOT NULL DEFAULT 'ONAY_BEKLIYOR'
               CHECK (durum IN ('ONAY_BEKLIYOR','AKTIF','TAMAMLANDI','IPTAL')),
  UNIQUE (donem, baslik)
);

CREATE TABLE proje_uyesi (
  proje_id    INT NOT NULL REFERENCES proje(id) ON DELETE CASCADE,
  ogrenci_id  INT NOT NULL REFERENCES kullanici(id),
  PRIMARY KEY (proje_id, ogrenci_id)
);

CREATE TABLE asama (                                                                    -- FR-11
  id          SERIAL PRIMARY KEY,
  proje_id    INT NOT NULL REFERENCES proje(id) ON DELETE CASCADE,
  sira        SMALLINT NOT NULL CHECK (sira > 0),
  baslik      VARCHAR(120) NOT NULL,
  aciklama    VARCHAR(1000),                                                             -- görevin ne istediği
  son_tarih   TIMESTAMPTZ NOT NULL,
  tamamlandi  BOOLEAN NOT NULL DEFAULT false,
  UNIQUE (proje_id, sira)
);

CREATE TABLE teslim (                                                                   -- FR-12, FR-13
  id             SERIAL PRIMARY KEY,
  asama_id       INT NOT NULL REFERENCES asama(id) ON DELETE CASCADE,
  yukleyen_id    INT NOT NULL REFERENCES kullanici(id),
  dosya_adi      VARCHAR(255) NOT NULL CHECK (lower(dosya_adi) ~ '\.(pdf|docx|zip)$'),
  dosya_boyut    INT NOT NULL CHECK (dosya_boyut BETWEEN 1 AND 20971520),               -- 20 MB
  teslim_tarihi  TIMESTAMPTZ NOT NULL DEFAULT now(),
  gec            BOOLEAN NOT NULL DEFAULT false,
  karar          teslim_karar NOT NULL DEFAULT 'INCELENIYOR',
  geri_bildirim  TEXT
);

CREATE TABLE bildirim (                                                                 -- FR-14
  id           SERIAL PRIMARY KEY,
  kullanici_id INT NOT NULL REFERENCES kullanici(id),
  tur          VARCHAR(30) NOT NULL,
  mesaj        TEXT NOT NULL,
  okundu       BOOLEAN NOT NULL DEFAULT false,
  olusturma    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE audit_log (                                                                -- NFR-03
  id           BIGSERIAL PRIMARY KEY,
  kullanici_id INT REFERENCES kullanici(id),
  islem        VARCHAR(40) NOT NULL,
  tablo        VARCHAR(40) NOT NULL,
  kayit_id     INT,
  zaman        TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------- Trigger'lar (iş kuralları) ----------
-- BR-02 + BR-05: yeni randevu talebi
CREATE FUNCTION fn_randevu_kontrol() RETURNS trigger AS $$
DECLARE bas TIMESTAMPTZ; bekleyen INT;
BEGIN
  SELECT baslangic INTO bas FROM musaitlik_slotu WHERE id = NEW.slot_id;
  IF bas < now() + interval '24 hours' THEN
    RAISE EXCEPTION 'BR-02: Randevu en az 24 saat önceden talep edilmelidir';
  END IF;
  SELECT count(*) INTO bekleyen FROM randevu WHERE ogrenci_id = NEW.ogrenci_id AND durum = 'BEKLEMEDE';
  IF bekleyen >= 2 THEN
    RAISE EXCEPTION 'BR-05: Öğrencinin en fazla 2 bekleyen talebi olabilir';
  END IF;
  RETURN NEW;
END $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_randevu_kontrol BEFORE INSERT ON randevu FOR EACH ROW EXECUTE FUNCTION fn_randevu_kontrol();

-- BR-04: biri onaylanınca aynı slottaki diğer bekleyenler otomatik reddedilir (+ FR-14 bildirim)
CREATE FUNCTION fn_randevu_onay() RETURNS trigger AS $$
BEGIN
  IF NEW.durum = 'ONAYLANDI' AND OLD.durum <> 'ONAYLANDI' THEN
    UPDATE randevu SET durum = 'REDDEDILDI', red_gerekcesi = 'Slot başka bir talebe verildi (BR-04)'
     WHERE slot_id = NEW.slot_id AND id <> NEW.id AND durum = 'BEKLEMEDE';
  END IF;
  IF NEW.durum IS DISTINCT FROM OLD.durum THEN
    INSERT INTO bildirim(kullanici_id, tur, mesaj)
    VALUES (NEW.ogrenci_id, 'RANDEVU_' || NEW.durum, 'Randevu talebiniz: ' || NEW.durum);
  END IF;
  NEW.guncelleme := now();
  RETURN NEW;
END $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_randevu_onay BEFORE UPDATE OF durum ON randevu FOR EACH ROW EXECUTE FUNCTION fn_randevu_onay();

-- BR-06: proje ekibi en fazla 2 öğrenci
CREATE FUNCTION fn_ekip_limit() RETURNS trigger AS $$
BEGIN
  IF (SELECT count(*) FROM proje_uyesi WHERE proje_id = NEW.proje_id) >= 2 THEN
    RAISE EXCEPTION 'BR-06: Proje ekibi en fazla 2 öğrenciden oluşur';
  END IF;
  RETURN NEW;
END $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_ekip_limit BEFORE INSERT ON proje_uyesi FOR EACH ROW EXECUTE FUNCTION fn_ekip_limit();

-- BR-07: son tarihten sonraki teslim 'geç' işaretlenir
CREATE FUNCTION fn_teslim_gec() RETURNS trigger AS $$
BEGIN
  NEW.gec := NEW.teslim_tarihi > (SELECT son_tarih FROM asama WHERE id = NEW.asama_id);
  RETURN NEW;
END $$ LANGUAGE plpgsql;
CREATE TRIGGER trg_teslim_gec BEFORE INSERT ON teslim FOR EACH ROW EXECUTE FUNCTION fn_teslim_gec();

-- FR-11: proje ilerleme yüzdesi
CREATE VIEW v_proje_ilerleme AS
SELECT p.id, p.baslik, count(a.id) AS asama_sayisi,
       count(a.id) FILTER (WHERE a.tamamlandi) AS tamamlanan,
       COALESCE(round(100.0 * count(a.id) FILTER (WHERE a.tamamlandi) / NULLIF(count(a.id),0)), 0) AS ilerleme_yuzde
FROM proje p LEFT JOIN asama a ON a.proje_id = p.id GROUP BY p.id, p.baslik;
