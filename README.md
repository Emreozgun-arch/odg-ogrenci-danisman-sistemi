# ODG – Öğrenci–Danışman Görüşme ve Proje Takip Sistemi

SE 342 Software Validation and Testing dersi dönem projesi.

Öğrenciler danışmanlarından randevu alır. Danışmanlar görüşme notu ve aksiyon maddesi girer. Proje ekipleri aşama teslimlerini yükler.

| Katman | Teknoloji |
|---|---|
| Uygulama | Java 21, Spring Boot 3.5 (Web, Data JPA, Validation) |
| Veritabanı | PostgreSQL 16, `odg_db` veritabanı, `odg` şeması |
| Test | JUnit 5 + AssertJ (gerçek PostgreSQL üzerinde) |
| CI | GitHub Actions (PostgreSQL servis konteyneri) |
| Proje yönetimi | JIRA – ODG projesi (Scrum, Sprint 1-4) |

## Klasör yapısı

```
src/main/java/com/maltepe/odg
  model/        JPA modelleri (12 tablo + v_proje_ilerleme görünümü + enum'lar)
  repository/   Spring Data JPA repository'leri
  web/          REST uç noktaları
src/test/java   Repository ve iş kuralı testleri
db/             schema.sql, seed.sql, test_rules.sql
docs/           Gereksinim analizi ve UML diyagramları
```

## Modeller

| Model | Tablo | Gereksinim |
|---|---|---|
| `Kullanici` | kullanici | FR-01, FR-02 |
| `DanismanAtamasi` | danisman_atamasi | FR-15, BR-01 |
| `MusaitlikSlotu` | musaitlik_slotu | FR-03, BR-09 |
| `Randevu` | randevu | FR-05..07, BR-02, BR-04, BR-05 |
| `GorusmeNotu`, `AksiyonMaddesi` | gorusme_notu, aksiyon_maddesi | FR-08 |
| `Proje`, `ProjeUyesi` | proje, proje_uyesi | FR-10, BR-06 |
| `Asama`, `Teslim` | asama, teslim | FR-11..13, BR-07 |
| `Bildirim` | bildirim | FR-14 |
| `AuditLog` | audit_log | NFR-03 |
| `ProjeIlerleme` (salt okunur) | v_proje_ilerleme | FR-11 |

Tablolar `db/schema.sql` ile oluşturulur. Hibernate `ddl-auto=validate` modunda çalışır. Bir model veritabanı şemasıyla uyuşmazsa uygulama başlamaz.

## Çalıştırma

1. Veritabanını oluşturun:
   ```
   createdb odg_db
   psql -d odg_db -f db/schema.sql
   psql -d odg_db -f db/seed.sql
   ```
2. Bağlantı bilgilerini ortam değişkenleriyle verin. Şifre repoda tutulmaz.
   ```
   DB_URL=jdbc:postgresql://localhost:5432/odg_db?currentSchema=odg
   DB_USERNAME=<kullanıcı>
   DB_PASSWORD=<şifre>
   ```
3. Uygulamayı başlatın:
   ```
   ./mvnw spring-boot:run      (Windows: mvnw.cmd spring-boot:run)
   ```

### Uç noktalar

| Yöntem | Yol | Açıklama |
|---|---|---|
| GET | `/api/health/db` | Veritabanı bağlantı kontrolü |
| GET | `/api/kullanicilar` | Kullanıcı listesi |
| GET | `/api/kullanicilar/{id}` | Tek kullanıcı |
| GET | `/api/randevular` | Randevular (slot bilgisiyle) |
| GET | `/api/projeler/ilerleme` | Proje ilerleme yüzdeleri |

## Testler

```
./mvnw test
```

Testler seed verisi yüklenmiş veritabanında çalışır. Her test transaction içinde koşar ve sonunda geri alınır. Kontrol edilen kurallar:

- FR-01: maltepe.edu.tr dışındaki e-posta adresleri reddedilir.
- BR-04: aynı slotta bir talep onaylanınca diğer bekleyen talepler otomatik reddedilir.
- BR-06: proje ekibi en fazla 2 öğrenciden oluşur.
- BR-07: son tarihten sonra yapılan teslim "geç" olarak işaretlenir.
- `v_proje_ilerleme` görünümü doğru yüzdeyi verir.

GitHub Actions her push'ta PostgreSQL 16 konteyneri açar, şemayı ve seed verisini yükler, ardından `./mvnw verify` çalıştırır.
