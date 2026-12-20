# Hata Kayıtları

Geliştirme ve test sırasında bulunan hatalar. Her kayıt JIRA'ya **Bug** olarak da girilir. Düzeltmeden sonra ilgili test yeniden koşuldu ve ardından **tüm test takımı (regresyon)** çalıştırıldı; son durumda 54 testin hepsi geçiyor.

Önem: **Yüksek** = ana akış çalışmıyor · **Orta** = bir özellik yanlış davranıyor · **Düşük** = görünüm veya erişilebilirlik

---

## HATA-01: Randevularım ekranı açılmıyor (500 hatası)
- **Önem:** Yüksek
- **Bulunduğu yer:** Sistem testi ST-02 (tarayıcı)
- **Tekrar üretme:**
  1. `reset-db.bat` ile seed verisini yükle, uygulamayı başlat.
  2. Ali Yılmaz (öğrenci) ile giriş yap.
  3. "Randevularım" sekmesine tıkla.
- **Beklenen:** Ali'nin randevuları listelenir.
- **Gerçekleşen:** Kırmızı hata kutusu çıkar. Sunucu `GET /api/randevular` için 409 döner; mesaj: `cannot execute INSERT in a read-only transaction`.
- **Kök neden:** Listeleme metodu `@Transactional(readOnly = true)` idi. Ama NFR-03 gereği aynı metot `audit_log` tablosuna erişim kaydı yazıyor (INSERT). Dosya indirme (`GET /api/teslimler/{id}/dosya`) da aynı durumdaydı.
- **Neden otomatik testler yakalamadı:** Testler her testi kendi yazılabilir transaction'ında çalıştırıp sonunda geri alıyor. Bu dış transaction, metodun salt-okunur ayarını etkisiz bırakıyor. Hata sadece gerçek kullanımda ortaya çıktı. Bu yüzden otomatik testlerin yanında tarayıcıda sistem testi de yapıyoruz.
- **Düzeltme:** İki metottan `readOnly = true` kaldırıldı (commit `807874c`, ODG-56).
- **Yeniden test:** Adımlar tekrarlandı, liste açıldı ve `audit_log`'a `RANDEVU_LISTELE` kaydı düştü. Dosya indirme de denendi. Ardından tüm testler koşuldu: geçti.

## HATA-02: Gizli formlar sayfa açılınca görünüyor
- **Önem:** Orta
- **Bulunduğu yer:** Sistem testi ST-02 (tarayıcı)
- **Tekrar üretme:**
  1. Emre Olca (danışman) ile giriş yap.
  2. "Randevu talepleri" sekmesini aç.
- **Beklenen:** Sadece "Onayla / Reddet / İptal" düğmeleri görünür. Red gerekçesi formu "Reddet"e basınca açılır.
- **Gerçekleşen:** Red gerekçesi, iptal ve not formlarının hepsi baştan açık görünür; ekran karışık.
- **Kök neden:** Formlar HTML `hidden` özelliğiyle gizleniyordu. Ama CSS'teki `.form { display: grid }` kuralı tarayıcının `hidden` davranışını ezdi.
- **Düzeltme:** CSS'e `[hidden] { display: none !important; }` eklendi (commit `3858671`, ODG-57).
- **Yeniden test:** Danışman, öğrenci ve koordinatör ekranlarında formların sadece düğmeyle açıldığı kontrol edildi.

## HATA-03: Seed verisindeki hiçbir hesapla giriş yapılamıyor
- **Önem:** Yüksek
- **Bulunduğu yer:** Giriş özelliği (FR-01) geliştirilirken
- **Tekrar üretme:**
  1. Seed verisini yükle.
  2. Ali Yılmaz hesabıyla `Odg2026!` şifresiyle giriş yapmayı dene.
- **Beklenen:** Giriş başarılı.
- **Gerçekleşen:** 401, "E-posta veya şifre hatalı".
- **Kök neden:** `seed.sql` dosyasındaki `sifre_hash` değerleri gerçek bcrypt hash'i değil, yer tutucu metinlerdi. Giriş özelliği yazılana kadar fark edilmedi, çünkü o zamana kadar şifre hiç kontrol edilmiyordu.
- **Düzeltme:** Tüm demo kullanıcılarına `Odg2026!` için üretilmiş gerçek bcrypt hash'i yazıldı (commit `b100337`).
- **Yeniden test:** `dogruSifreIleGirisRolDoner_FR01` testi eklendi. Dört rolün hepsiyle tarayıcıdan giriş yapıldı.

## HATA-04 (test hatası): Giriş sonrası API testleri 401 alıyor
- **Önem:** Orta (ürün değil, test kodu hatası)
- **Bulunduğu yer:** API testleri ilk kez koşulurken
- **Tekrar üretme:** `./mvnw test` çalıştır. Giriş yaptıktan sonra korumalı uç nokta çağıran her test 401 alır.
- **Beklenen:** Giriş yapılmış oturumla 200.
- **Gerçekleşen:** 401 "Oturum açmanız gerekiyor".
- **Kök neden:** Güvenlik gereği, giriş sırasında eski oturum geçersiz kılınıp yeni oturum açılıyor (session fixation koruması). Test yardımcısı ise elindeki *eski* oturumu kullanmaya devam ediyordu. Yani ürün doğru çalışıyordu, test yanlış varsayımdaydı.
- **Düzeltme:** `ApiTestBase.giris()` artık girişin döndürdüğü yeni oturumu kullanıyor (commit `b100337`).
- **Yeniden test:** Tüm API testleri geçti. Güvenlik davranışını ayrıca `cikistanSonraOturumKapanir` testi doğruluyor.

## HATA-05 (test verisi hatası): BR-05 testi yanlış nedenle başarısız
- **Önem:** Düşük (test verisi)
- **Bulunduğu yer:** `enFazlaIkiBekleyenTalep_BR05` testi
- **Tekrar üretme:** Testi Mehmet (öğrenci 5) ile çalıştır. 2. talep beklenenden önce reddedilir.
- **Beklenen:** İlk iki talep kabul edilir, üçüncü BR-05 ile reddedilir.
- **Gerçekleşen:** İkinci talep reddedildi.
- **Kök neden:** Seed verisinde Mehmet'in zaten 1 bekleyen talebi vardı. Kural doğru çalışıyordu; test, başlangıç verisini yanlış varsaymıştı.
- **Düzeltme:** Test, seed'de bekleyen talebi olmayan Ayşe ile yazıldı (commit `b100337`).
- **Ders:** Test verisi (seed) test tasarımının parçasıdır. Her test, başlangıç durumunu belgelenmiş seed'e göre kurmalı.

## HATA-06: Giriş ekranında başlık sırası atlanıyor (erişilebilirlik)
- **Önem:** Düşük
- **Bulunduğu yer:** Otomatik tasarım/erişilebilirlik taraması
- **Tekrar üretme:** Giriş ekranının başlık yapısını ekran okuyucuyla veya tarayıcı erişilebilirlik ağacıyla incele.
- **Beklenen:** h1 → h2 → h3 sırası.
- **Gerçekleşen:** h1 "Giriş yap"tan sonra doğrudan h3 "Demo hesapları" geliyordu. Ekran okuyucu kullanıcıları için belge yapısı bozuktu.
- **Düzeltme:** Başlık seviyeleri düzeltildi (commit `abac733`).
- **Yeniden test:** Tarama yeniden çalıştırıldı: 0 bulgu.
