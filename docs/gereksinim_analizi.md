# Öğrenci–Danışman Görüşme ve Proje Takip Sistemi — Gereksinim Analizi

## 1. Amaç

Öğrencilerin danışmanlarıyla görüşme randevusu almasını, görüşme notlarının ve aksiyon maddelerinin kayıt altına alınmasını ve dönem/bitirme projelerinin aşama aşama takip edilmesini tek bir web tabanlı sistemde toplamak. Bugün e-posta, Teams mesajı ve kapı önü bekleme ile yürüyen süreci izlenebilir, ölçülebilir ve şeffaf hale getirmek.

## 2. Kapsam
**Kapsam içi**

• Kullanıcı girişi ve rol tabanlı yetkilendirme
• Danışmanın müsaitlik takvimi (görüşme slotları)
• Randevu talebi, onay/red, iptal ve erteleme
• Görüşme notları ve aksiyon maddeleri
• Proje oluşturma, proje ekibi (en fazla 2 öğrenci) ve danışman bağlantısı
• Proje aşamaları (milestone), teslim yükleme ve danışman geri bildirimi
• Sistem içi ve e-posta bildirimleri
• Koordinatör için öğrenci-danışman ataması ve raporlar

**Kapsam dışı**

• Öğrenci Bilgi Sistemi (OBS) ile not/transkript entegrasyonu
• Video görüşme altyapısı (Teams/Zoom linki sadece metin olarak girilir)
• Native mobil uygulama (web arayüzü mobil uyumlu olacak)
• İntihal kontrolü ve not verme (resmi notlandırma)

## 3. Kullanıcı Rolleri

- **Öğrenci:** Danışmanın müsait slotlarını görür, randevu talep eder/iptal eder, görüşme geçmişini ve notlarını okur, projesini oluşturur ve aşama teslimlerini yükler.
- **Danışman (Öğretim Üyesi):** Müsaitlik slotlarını tanımlar, randevu taleplerini onaylar/reddeder, görüşme notu ve aksiyon maddesi girer, proje aşamalarını tanımlar ve teslimlere geri bildirim verir.
- **Bölüm Koordinatörü:** Öğrenci-danışman atamasını yapar, bölüm geneli görüşme ve proje ilerleme raporlarını görür.
- **Sistem Yöneticisi:** Kullanıcı hesaplarını ve rollerini yönetir, sistem ayarlarını ve logları izler.

## 4. İşlevsel Gereksinimler

### FR-01 Kurumsal e-posta ve şifre ile giriş

Bir kullanıcı olarak kurumsal e-postam (@maltepe.edu.tr) ve şifremle giriş yapmak istiyorum, böylece rolüme uygun ekrana ulaşırım.

**Kabul kriterleri**

• Sadece @maltepe.edu.tr uzantılı e-postalar kabul edilir.
• Başarılı girişte kullanıcı rolüne ait ana sayfaya yönlenir.
• Art arda 5 hatalı denemede hesap 15 dakika kilitlenir.

**Nasıl test edilir:** Geçerli/geçersiz e-posta ve şifre kombinasyonlarıyla giriş denenir; 5 hatalı denemeden sonra 6. denemede doğru şifrenin de reddedildiği ve 15 dk sonra kabul edildiği doğrulanır.

### FR-02 Rol tabanlı yetkilendirme

Sistem yöneticisi olarak her kullanıcıya rol (Öğrenci, Danışman, Koordinatör, Yönetici) atamak istiyorum, böylece herkes sadece yetkili olduğu işlemleri yapar.

**Kabul kriterleri**

• Her kullanıcının tam olarak bir rolü vardır.
• Yetkisiz bir sayfaya/API'ye erişim 403 döner.
• Öğrenci başka bir öğrencinin randevu ve notlarını göremez.

**Nasıl test edilir:** Her rol için yetki matrisi çıkarılır; her hücre için izinli/izinsiz istek gönderilip beklenen 200/403 cevabı kontrol edilir (öğrenci A ile öğrenci B'nin randevu ID'sine erişim denemesi dahil).

### FR-03 Danışmanın müsaitlik slotu tanımlaması

Danışman olarak haftalık görüşme saatlerimi slot olarak tanımlamak istiyorum, böylece öğrenciler sadece uygun olduğum saatlerde randevu alabilir.

**Kabul kriterleri**

• Slot başlangıç-bitiş, yer (oda/online link) bilgisi içerir.
• Slot süresi 15-60 dakika arasıdır.
• Aynı danışmanın çakışan iki slotu olamaz.
• Tekrarlayan (her hafta) slot oluşturulabilir.

**Nasıl test edilir:** Sınır değer analizi: 14, 15, 60, 61 dakikalık slotlar denenir (15 ve 60 kabul, diğerleri red). Çakışan slot eklenmeye çalışılıp hata mesajı doğrulanır.

### FR-04 Öğrencinin müsait slotları görüntülemesi

Öğrenci olarak danışmanımın boş slotlarını takvim görünümünde görmek istiyorum, böylece bana uygun saati seçebilirim.

**Kabul kriterleri**

• Sadece kendi danışmanının slotları listelenir.
• Dolu veya geçmiş slotlar seçilemez.
• Haftalık takvim ve liste görünümü vardır.

**Nasıl test edilir:** Bir slot onaylı randevu ile doldurulur ve başka bir öğrencinin ekranında seçilemez göründüğü kontrol edilir; geçmiş tarihli slot ile aynı kontrol yapılır.

### FR-05 Randevu talebi oluşturma

Öğrenci olarak seçtiğim slot için konu ve açıklama yazarak randevu talebi göndermek istiyorum.

**Kabul kriterleri**

• Konu alanı zorunludur (en fazla 150 karakter).
• Talep 'Beklemede' durumunda oluşturulur ve danışmana bildirim gider.
• Görüşmeye 24 saatten az kalan slot için talep oluşturulamaz (BR-02).
• Öğrencinin aynı anda en fazla 2 bekleyen talebi olabilir (BR-05).

**Nasıl test edilir:** Konu boş / 150 / 151 karakter ile talep denenir; 23 ve 25 saat sonrasındaki slotlar için talep denenir; 3. bekleyen talebin reddedildiği doğrulanır; danışmanın bildirim kutusunda kaydın oluştuğu kontrol edilir.

### FR-06 Danışmanın talebi onaylaması / reddetmesi

Danışman olarak gelen randevu taleplerini onaylamak veya gerekçe yazarak reddetmek istiyorum.

**Kabul kriterleri**

• Onaylanan talep 'Onaylandı' olur, slot dolu işaretlenir.
• Red için gerekçe zorunludur.
• Aynı slota ait diğer bekleyen talepler otomatik reddedilir (BR-04).
• Öğrenciye karar bildirimi gider.

**Nasıl test edilir:** Aynı slota iki öğrenci talep gönderir; biri onaylanınca diğerinin otomatik 'Reddedildi' olduğu ve iki öğrenciye de doğru bildirimin gittiği kontrol edilir. Gerekçesiz red denemesi hata vermelidir.

### FR-07 Randevu iptali ve ertelenmesi

Öğrenci veya danışman olarak onaylı bir randevuyu iptal etmek ya da başka bir slota ertelemek istiyorum.

**Kabul kriterleri**

• Öğrenci görüşmeye 2 saatten az kala iptal edemez (BR-03); danışman her zaman edebilir.
• İptal gerekçesi zorunludur ve karşı tarafa bildirim gider.
• İptal edilen slot tekrar müsait olur.

**Nasıl test edilir:** Görüşmeye 1 sa 59 dk ve 2 sa 1 dk kala öğrenci hesabıyla iptal denenir; danışman hesabıyla 10 dk kala iptal denenir. İptal sonrası slotun başka öğrenciye açıldığı doğrulanır.

### FR-08 Görüşme notu ve aksiyon maddeleri

Danışman olarak görüşme sonrası not ve öğrenciden beklediğim aksiyon maddelerini (teslim tarihli) kaydetmek istiyorum.

**Kabul kriterleri**

• Not sadece 'Tamamlandı' durumundaki randevuya girilebilir.
• Aksiyon maddesi açıklama, son tarih ve durum (açık/tamamlandı) içerir.
• Öğrenci notu okuyabilir ama düzenleyemez (BR-08).

**Nasıl test edilir:** Gelecek tarihli randevuya not girişi denenir (red). Öğrenci hesabıyla notu düzenleme isteği gönderilir (403). Aksiyon maddesi tamamlandı yapılınca durumun her iki tarafta güncellendiği kontrol edilir.

### FR-09 Görüşme geçmişinin görüntülenmesi

Öğrenci/danışman olarak geçmiş görüşmeleri tarih, konu ve notlarıyla listelemek ve filtrelemek istiyorum.

**Kabul kriterleri**

• Liste tarih aralığı ve duruma göre filtrelenir.
• Danışman tüm öğrencilerini, öğrenci sadece kendisini görür.

**Nasıl test edilir:** Farklı tarih aralıklarında örnek veri ile filtre sonuçlarının beklenen kayıt sayısıyla eşleştiği kontrol edilir.

### FR-10 Proje oluşturma ve ekip tanımı

Öğrenci olarak projemi başlık, açıklama ve ekip arkadaşımla birlikte oluşturmak istiyorum, böylece danışmanım projeyi takip edebilir.

**Kabul kriterleri**

• Proje başlığı zorunlu ve dönem içinde benzersizdir.
• Ekip en fazla 2 öğrenciden oluşur (BR-06).
• Proje danışman onayından sonra 'Aktif' olur.

**Nasıl test edilir:** 1, 2 ve 3 kişilik ekiplerle proje oluşturma denenir (3 kişilik red). Aynı dönemde aynı başlıkla ikinci proje denenir (red).

### FR-11 Proje aşamalarının (milestone) tanımlanması

Danışman olarak projeye aşamalar (ör. Gereksinim, Tasarım, Uygulama, Test) ve teslim tarihleri tanımlamak istiyorum.

**Kabul kriterleri**

• Aşama başlık, açıklama, son teslim tarihi içerir.
• Aşamalar sıralıdır; ilerleme yüzdesi tamamlanan aşamalara göre hesaplanır.

**Nasıl test edilir:** 4 aşamalı projede 2 aşama tamamlanınca ilerlemenin %50 gösterildiği doğrulanır.

### FR-12 Aşama teslimi (dosya yükleme)

Öğrenci olarak bir aşamaya dosya ve açıklama yükleyerek teslim yapmak istiyorum.

**Kabul kriterleri**

• İzin verilen türler: pdf, docx, zip; en fazla 20 MB.
• Son tarihten sonra yapılan teslim 'Geç' işaretlenir (BR-07).
• Teslim sonrası değişiklik sadece danışman tekrar açarsa yapılabilir.

**Nasıl test edilir:** 20 MB ve 20 MB+1 bayt dosya, .exe dosya yüklenir; son tarihten 1 dk önce ve sonra teslim yapılıp 'Geç' işaretinin doğru konduğu kontrol edilir.

### FR-13 Teslim değerlendirme ve geri bildirim

Danışman olarak teslimi inceleyip 'Kabul / Revizyon gerekli' kararı ve yorum vermek istiyorum.

**Kabul kriterleri**

• Karar ve yorum öğrenciye bildirilir.
• 'Revizyon gerekli' kararı aşamayı yeniden teslime açar.

**Nasıl test edilir:** Revizyon kararından sonra öğrencinin aynı aşamaya yeni sürüm yükleyebildiği ve eski sürümün geçmişte durduğu doğrulanır.

### FR-14 Bildirimler ve hatırlatmalar

Kullanıcı olarak randevu ve teslimlerle ilgili sistem içi ve e-posta bildirimi almak istiyorum, böylece hiçbir şeyi kaçırmam.

**Kabul kriterleri**

• Randevu talebi, onay, red, iptal anında bildirim üretilir.
• Görüşmeden 24 saat önce hatırlatma gönderilir.
• Aşama son tarihinden 3 gün önce hatırlatma gönderilir.
• Bildirim okundu/okunmadı olarak işaretlenebilir.

**Nasıl test edilir:** Sistem saati simüle edilerek (test saati) 24 saat ve 3 gün kala hatırlatmaların tam bir kez üretildiği; her olay tipi için doğru alıcıya doğru metnin gittiği kontrol edilir.

### FR-15 Koordinatörün öğrenci-danışman ataması

Koordinatör olarak öğrencileri danışmanlara (tek tek veya CSV ile toplu) atamak istiyorum.

**Kabul kriterleri**

• Bir öğrencinin bir dönemde tek aktif danışmanı olur (BR-01).
• CSV'de hatalı satırlar raporlanır, doğru satırlar işlenir.

**Nasıl test edilir:** Bir öğrenciye aynı dönemde ikinci danışman atanmaya çalışılır (red). 10 satırlık, 2 hatalı satır içeren CSV yüklenip 8 başarılı + 2 hata raporu beklenir.

### FR-16 Raporlama

Koordinatör olarak danışman başına görüşme sayısı, iptal oranı ve proje ilerleme durumlarını raporlamak ve Excel/PDF indirmek istiyorum.

**Kabul kriterleri**

• Rapor tarih aralığı ve danışmana göre filtrelenir.
• Rapordaki sayılar veritabanındaki kayıtlarla birebir eşleşir.

**Nasıl test edilir:** Bilinen örnek veri (seed) yüklenir; rapordaki her sayı elle hesaplanan beklenen değerle karşılaştırılır.

## 5. İşlevsel Olmayan Gereksinimler

- **NFR-01 Performans:** Sayfalar 200 eş zamanlı kullanıcıda 2 saniyenin altında yanıt verir.  
  *Test:* JMeter ile 200 sanal kullanıcı, 10 dk yük testi; 95. yüzdelik yanıt süresi < 2 sn olmalı.
- **NFR-02 Güvenlik:** Şifreler bcrypt ile hash'lenir, tüm trafik HTTPS üzerindedir, oturum 30 dk hareketsizlikte sona erer.  
  *Test:* Veritabanında düz metin şifre olmadığı sorgu ile kontrol edilir; HTTP isteğinin HTTPS'e yönlendiği ve 31. dakikada oturumun düştüğü test edilir; OWASP ZAP taraması yapılır.
- **NFR-03 Gizlilik / KVKK:** Görüşme notlarına sadece ilgili öğrenci, danışman ve koordinatör erişir; tüm erişimler loglanır.  
  *Test:* Yetkisiz kullanıcılarla not erişimi denenir (403) ve her erişimin audit_log tablosuna yazıldığı kontrol edilir.
- **NFR-04 Kullanılabilirlik:** Öğrenci randevu talebini giriş sonrası en fazla 3 adımda tamamlar; arayüz Türkçe ve İngilizce'dir.  
  *Test:* 5 kullanıcıyla kullanılabilirlik testi; adım sayısı ve görev tamamlama süresi ölçülür; dil değiştirince tüm metinlerin çevrildiği kontrol edilir.
- **NFR-05 Uyumluluk:** Chrome, Edge, Firefox son 2 sürümünde ve 360 px genişliğinde mobil ekranda düzgün çalışır.  
  *Test:* Tarayıcı matrisi ve mobil görünüm üzerinde ana senaryolar (giriş, randevu, teslim) manuel/otomatik çalıştırılır.
- **NFR-06 Güvenilirlik:** Dönem içinde %99 erişilebilirlik; veritabanı günlük yedeklenir ve yedekten 1 saatte geri dönülebilir.  
  *Test:* Uptime izleme raporu incelenir; test ortamında yedekten geri yükleme tatbikatı yapılıp süre ölçülür.
- **NFR-07 Bakım yapılabilirlik:** Kodun birim test kapsamı en az %70; her commit'te otomatik testler çalışır.  
  *Test:* CI raporundaki kapsam yüzdesi kontrol edilir; testi kırılan commit'in birleştirilemediği doğrulanır.

## 6. İş Kuralları

- **BR-01:** Bir öğrencinin bir akademik dönemde yalnızca bir aktif danışmanı olur.
- **BR-02:** Randevu talebi görüşme saatinden en az 24 saat önce yapılmalıdır.
- **BR-03:** Öğrenci onaylı randevuyu görüşmeye 2 saatten az kala iptal edemez; danışman her zaman iptal edebilir.
- **BR-04:** Bir slot için yalnızca bir onaylı randevu olabilir; biri onaylanınca diğer bekleyen talepler otomatik reddedilir.
- **BR-05:** Bir öğrencinin aynı anda en fazla 2 'Beklemede' randevu talebi olabilir.
- **BR-06:** Proje ekibi en az 1, en fazla 2 öğrenciden oluşur ve ekip üyeleri aynı danışmana bağlıdır.
- **BR-07:** Son tarihten sonra yapılan teslim 'Geç' olarak işaretlenir; teslimden sonra değişiklik danışman tekrar açarsa yapılabilir.
- **BR-08:** Görüşme notu görüşmeden sonra en geç 48 saat içinde danışman tarafından girilir; öğrenci okuyabilir, düzenleyemez.
- **BR-09:** Görüşme slotu 15 ile 60 dakika arasında olmalıdır ve aynı danışmanın slotları çakışamaz.

## 7. Belirsiz Noktalar / Sorular

1. Kimlik doğrulama üniversitenin SSO/LDAP altyapısı ile mi yapılacak, yoksa sistem kendi hesaplarını mı tutacak?
2. Görüşmeler yüz yüze mi, online mı, ikisi birden mi? Online ise Teams/Zoom linki sistem tarafından otomatik mi oluşturulacak?
3. Danışman ataması koordinatör tarafından elle mi yapılacak, yoksa OBS'den otomatik mi gelecek?
4. Proje ekibindeki iki öğrencinin danışmanı farklıysa proje hangi danışmana bağlanacak?
5. Bildirimler sadece e-posta ve sistem içi mi olacak, SMS/mobil push gerekli mi?
6. Teslim dosyaları için kesin boyut ve tür sınırları nedir? (Varsayım: 20 MB, pdf/docx/zip)
7. Görüşme notlarının tamamı öğrenciye açık mı olacak, yoksa danışmanın özel (öğrenciye kapalı) not alanı olacak mı?
8. Grup görüşmesi (aynı slota birden fazla öğrenci) desteklenecek mi?
9. Danışman izinli/raporlu olduğunda geçici danışman ataması gerekiyor mu?
10. Veriler (notlar, teslimler) mezuniyetten sonra ne kadar süre saklanacak? (KVKK saklama süresi)
11. 'Geç teslim' için puan kesintisi sistemde hesaplanacak mı, yoksa sadece işaretlenecek mi?