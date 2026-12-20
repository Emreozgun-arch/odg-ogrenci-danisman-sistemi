# ODG – Öğrenci–Danışman Görüşme ve Proje Takip Sistemi

SE 342 Software Validation and Testing dersi dönem projesi.

Öğrenciler danışmanlarından randevu alır. Danışmanlar görüşme notu ve aksiyon maddesi girer. Proje ekipleri aşama teslimlerini yükler, danışman kabul eder ya da revizyon ister. Koordinatör öğrencilere danışman atar ve rapor alır.

Uygulama bir web uygulamasıdır: tarayıcıda `http://localhost:8090` adresinden açılır. Her rol (öğrenci, danışman, koordinatör) giriş yaptıktan sonra kendi ekranlarını görür.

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
  web/          REST uç noktaları, oturum (Kimlik), hata yönetimi, bildirimler
src/main/resources/static/index.html   Web arayüzü (tek sayfa, rol bazlı sekmeler)
src/test/java   Repository testleri ve API (entegrasyon) testleri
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

### Hızlı yol (Windows): `baslat.bat` dosyasına çift tıklayın

Gerekenler: **Java 21** ([adoptium.net](https://adoptium.net)) ve **PostgreSQL 16** ([postgresql.org](https://www.postgresql.org/download/windows/)). Maven gerekmez; ilk çalıştırmada internetten indirilir.

Script PostgreSQL kullanıcı adını (varsayılan `postgres`) ve şifresini sorar, ardından:
1. `odg_db` veritabanını oluşturur (yoksa),
2. `db/schema.sql` ve `db/seed.sql` ile tabloları, iş kurallarını ve demo verilerini yükler,
3. uygulamayı başlatır ve tarayıcıda `http://localhost:8090` adresini açar.

Giriş ekranındaki demo hesaplarından birine tıklayıp **Giriş yap**'a basmak yeterlidir (şifre `Odg2026!`). Script her çalıştığında demo verileri baştan yüklenir. Şifre hiçbir dosyaya kaydedilmez.

### Elle kurulum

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
4. Tarayıcıda `http://localhost:8090` adresini açın.

### Demo hesapları

Tüm örnek kullanıcıların şifresi `Odg2026!` (veritabanında bcrypt ile saklanır).

| Kullanıcı | E-posta | Rol | Not |
|---|---|---|---|
| Emre Olca | emreolca@maltepe.edu.tr | Danışman | Ali, Ayşe ve Mehmet'in danışmanı |
| Zeynep Arslan | zeynep.arslan@maltepe.edu.tr | Danışman | Can'ın danışmanı |
| Bölüm Koordinatörü | koordinator@maltepe.edu.tr | Koordinatör | Atama ve rapor |
| Ali Yılmaz | 230706001@maltepe.edu.tr | Öğrenci | Projesi var (Ayşe ile) |
| Ayşe Demir | 230706002@maltepe.edu.tr | Öğrenci | Projesi var (Ali ile) |
| Mehmet Kaya | 230706003@maltepe.edu.tr | Öğrenci | Projesi yok: proje oluşturma demosu için |
| Can Öztürk | 230706004@maltepe.edu.tr | Öğrenci | Başka danışmana bağlı: yetki testleri için |

Örnek bir demo akışı:
1. Mehmet slot seçip randevu talep eder, sonra proje oluşturur.
2. Emre Olca talebi onaylar, görüşmeyi "yapıldı" yapar, not ve aksiyon maddesi girer; projeyi onaylar ve açıklaması ile son tarihi olan bir görev (aşama) ekler.
3. Mehmet aşamaya PDF yükler. Danışman revizyon ister, Mehmet yeni sürümü yükler, danışman kabul eder (ilerleme %100).
4. Koordinatör raporu görür ve CSV olarak indirir.

### Uç noktalar

Oturum gerektiren uç noktalar oturum yoksa `401`, rol veya kayıt sahipliği uygun değilse `403` döner (FR-02). Hatalar `{"hata": "..."}` biçimindedir ve ihlal edilen kuralın numarasını içerir (ör. `BR-02: ...`).

| Yöntem | Yol | Kim | Gereksinim |
|---|---|---|---|
| POST | `/api/auth/giris`, `/api/auth/cikis` · GET `/api/auth/ben` | herkes | FR-01, NFR-02 |
| GET / POST / DELETE | `/api/slotlar`, `/api/slotlar/{id}` | öğrenci (görür), danışman | FR-03, FR-04, BR-09 |
| GET / POST | `/api/randevular` | öğrenci, danışman, koordinatör | FR-05, FR-09, BR-02, BR-05 |
| POST | `/api/randevular/{id}/onayla` · `/reddet` · `/iptal` · `/sonuc` · `/not` | danışman (iptal: öğrenci de) | FR-06..08, BR-03, BR-04, BR-08 |
| POST | `/api/aksiyonlar/{id}/tamamla` | ilgili öğrenci / danışman | FR-08 |
| GET / POST | `/api/projeler` · POST `/api/projeler/{id}/onayla` · `/asamalar` | öğrenci, danışman | FR-10, FR-11, BR-06 |
| POST | `/api/asamalar/{id}/teslim` (multipart) | ekip üyesi | FR-12, BR-07 |
| GET | `/api/teslimler/{id}/dosya` | ekip, danışman, koordinatör | FR-12 |
| POST | `/api/teslimler/{id}/degerlendir` | danışman | FR-13 |
| GET / POST | `/api/bildirimler`, `/api/bildirimler/{id}/okundu`, `/api/bildirimler/okundu` | herkes (kendi bildirimleri) | FR-14 |
| GET / POST | `/api/atamalar`, `/api/atamalar/{id}/pasif` | koordinatör | FR-15, BR-01 |
| GET | `/api/rapor`, `/api/rapor.csv` | koordinatör, danışman (kendisi) | FR-16 |
| GET | `/api/health/db` | herkes | – |

### Kapsam dışı bırakılanlar

Bu sürümde yapılmayanlar (JIRA backlog'da duruyor):
- E-posta bildirimi (FR-14): bildirimler ve hatırlatmalar sistem içidir.
- CSV ile toplu danışman ataması (FR-15): atama tek tek yapılır.
- Randevu erteleme (FR-07): iptal edip yeni slot için talep oluşturulur.
- Haftalık takvim görünümü (FR-04): slotlar liste olarak gösterilir.
- İngilizce arayüz (NFR-04) ve HTTPS (NFR-02): yerel geliştirme ortamında HTTP kullanılır.
- PDF rapor (FR-16): rapor Excel'de açılan CSV olarak indirilir.

## Testler

```
./mvnw test
```

Testler seed verisi yüklenmiş veritabanında çalışır (`db/schema.sql` + `db/seed.sql`). Her test kendi transaction'ında koşar ve sonunda geri alınır; veritabanı değişmez. Toplam 54 test vardır:

| Sınıf | Tür | Kapsam |
|---|---|---|
| `RepositoryTests` (7) | Veritabanı / repository | FR-01 e-posta kısıtı, BR-04, BR-06, BR-07, ilerleme görünümü |
| `AuthApiTests` (9) | API entegrasyon (MockMvc) | Giriş, hatalı şifre, 5 denemede kilit, 401/403, çıkış |
| `RandevuApiTests` (19) | API entegrasyon | Slot (BR-09, tekrar), talep (FR-05, BR-02, BR-05), onay/red (BR-04), iptal (BR-03), not (FR-08, BR-08), filtre ve görünürlük (FR-04, FR-09) |
| `ProjeApiTests` (19) | API entegrasyon | Proje ve ekip (FR-10, BR-06), görev açıklaması ve yetkisi (FR-11), dosya türü/boyutu (FR-12), geç teslim (BR-07), revizyon döngüsü (FR-13), indirme yetkisi, bildirim ve hatırlatma (FR-14), atama (BR-01), rapor sayıları (FR-16) |

GitHub Actions her push'ta PostgreSQL 16 konteyneri açar, şemayı ve seed verisini yükler, ardından `./mvnw verify` çalıştırır.

**Her gereksinimin hangi testle doğrulandığı** [docs/izlenebilirlik.md](docs/izlenebilirlik.md) dosyasındadır (izlenebilirlik matrisi + tarayıcıda yapılan sistem testleri ST-01…ST-06). Test sırasında bulunan hatalar; tekrar üretme adımları, beklenen/gerçekleşen sonuç, kök neden ve yeniden test bilgisiyle [docs/hata_kayitlari.md](docs/hata_kayitlari.md) dosyasındadır.

## LLM kullanımı

Ders yönergesi gereği LLM kullanımı burada belgelenmiştir.

| Aşama | Araç | Ne için kullanıldı | Yapılan önemli düzeltmeler |
|---|---|---|---|
| Gereksinim analizi, JIRA planı | Claude (Anthropic) | Kullanıcı hikâyeleri, kabul kriterleri ve iş kuralları taslağı | Kurallar ders açıklamasındaki belirsiz noktalara göre (onay, geç teslim, onaylı teslimin değişmesi) netleştirildi |
| Veritabanı ve uygulama | Claude Code | Şema, trigger'lar, JPA modelleri, REST uç noktaları ve web arayüzü | Uç noktalar gereksinim numaralarıyla tek tek karşılaştırıldı |
| Test | Claude Code | API test senaryoları (her gereksinim için olumlu ve olumsuz durum) | Testler ilk çalıştırmada oturum yenilendiği için 401 aldı; test yardımcısı yeni oturumu kullanacak şekilde düzeltildi. Bir test seed verisinde zaten bekleyen talebi olan öğrenciyle yazılmıştı; doğru kullanıcıya alındı |
| Elle (dinamik) deneme | Tarayıcı | Üç rolle uçtan uca akış | Randevu listesi ve dosya indirme salt-okunur transaction içinde audit log yazmaya çalışıyordu (otomatik testler bunu yakalamadı, çünkü testler yazılabilir transaction içinde koşuyor); düzeltildi. Gizli formlar CSS yüzünden görünüyordu; düzeltildi |

Üretilen tüm kod ve testler okunmuş, çalıştırılmış ve sonuçları kontrol edilmiştir.
