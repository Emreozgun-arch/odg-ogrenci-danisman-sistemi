# Gereksinim → Test İzlenebilirlik Matrisi

Bu belge her gereksinimin **hangi testle doğrulandığını** gösterir. Gereksinimlerin kendisi [gereksinim_analizi.md](gereksinim_analizi.md) dosyasındadır.

- **Otomatik testler:** `./mvnw test` (54 test, hepsi geçiyor; GitHub Actions her push'ta çalıştırır). Test adlarının sonundaki etiket (`_FR05`, `_BR02` …) doğruladığı gereksinimi gösterir.
- **Sistem testleri (ST-xx):** tarayıcıda uçtan uca elle yapılan senaryolar; bu belgenin sonunda adım adım yazılıdır.
- Test sınıfları: `AuthApiTests` (A), `RandevuApiTests` (R), `ProjeApiTests` (P), `RepositoryTests` (D). Hepsi `src/test/java/com/maltepe/odg/` altındadır.

Durum: ✅ doğrulandı · 🟡 kısmen (eksik kısım yazılı) · ⛔ kapsam dışı (bu sürümde yok)

## 1. Proje tanımındaki temel kapsam

| Hocanın tanımındaki madde | Karşılayan gereksinimler | Testler |
|---|---|---|
| Grup ve proje yönetimi (en fazla 2 kişi, danışman eşleştirmesi) | FR-10, FR-15, BR-01, BR-06 | P: `ekipArkadasiAyniDanismanaBagliOlmali_BR06`, `birOgrenciyeIkinciAktifDanismanAtanamaz_BR01`; D: `projeEkibiEnFazlaIkiKisi_BR06` |
| Görüşme planlama | FR-03 … FR-09, BR-02 … BR-05, BR-08, BR-09 | R: 19 test (aşağıda) |
| Görev takibi (açıklama + son tarih + ilerleme) | FR-11 | P: `gorevAciklamasiZorunlu_FR11`, `sadeceProjeninDanismaniGorevAtar_FR11_FR02`, `kabulAsamayiTamamlarVeIlerlemeArtar_FR11_FR13`; D: `projeIlerlemeGorunumuOkunur` |
| Teslim ve geri bildirim, eski teslimler korunur | FR-12, FR-13, BR-07 | P: `teslimSonrasiDegisiklikSadeceRevizyonla_FR12_FR13` (2. teslimden sonra 1. teslim ve geri bildirimi hâlâ listede) |
| Yetkilendirme | FR-02, NFR-03 | A: `ogrenciKoordinatorEkraninaErisemez_FR02`, `ogrenciSlotAcamaz_FR02`, `oturumsuzErisim401`; P: `ogrenciSadeceKendiProjesiniGorur_FR02`, `yuklenenDosyaIndirilir_BaskasiIndiremez`; R: `baskaDanismanTalebiOnaylayamaz_FR02`, `ogrenciSadeceKendiRandevulariniGorur_FR09` |

## 2. İşlevsel gereksinimler

| Gereksinim | Kabul kriteri | Test(ler) | Durum |
|---|---|---|---|
| FR-01 Giriş | Sadece @maltepe.edu.tr; yanlış şifre; 5 hatada 15 dk kilit | A: `dogruSifreIleGirisRolDoner_FR01`, `kurumDisiEpostaReddedilir_FR01`, `yanlisSifre401VeKalanDenemeSayisi_FR01`, `besHataliDenemedeHesapKilitlenir_FR01`; D: `maltepeDisiEmailReddedilir_FR01`; ST-01 | ✅ |
| FR-02 Rol tabanlı yetki | Rol dışı ekran/işlem 403, oturumsuz 401 | A: `oturumsuzErisim401`, `ogrenciKoordinatorEkraninaErisemez_FR02`, `ogrenciSlotAcamaz_FR02`, `cikistanSonraOturumKapanir`; R: `baskaDanismanTalebiOnaylayamaz_FR02`; P: `ogrenciSadeceKendiProjesiniGorur_FR02`, `sadeceProjeninDanismaniGorevAtar_FR11_FR02` | ✅ |
| FR-03 Müsaitlik slotu | Tek ve haftalık tekrarlayan slot | R: `danismanSlotAcar_TekrarlayanSlot_FR03` | ✅ |
| FR-04 Slotları görme | Öğrenci sadece kendi danışmanının boş slotlarını görür | R: `ogrenciSadeceKendiDanismanininSlotlariniGorur_FR04`, `baskaDanismaninSlotunaTalepOlusturulamaz_FR04` | 🟡 liste var, haftalık takvim görünümü yok |
| FR-05 Randevu talebi | Konu zorunlu, durum Beklemede, danışmana bildirim | R: `konuZorunlu_FR05`, `talepBeklemedeOlusurVeDanismanaBildirimGider_FR05_FR14`; ST-02 | ✅ |
| FR-06 Onay / red | Red gerekçesi zorunlu; aynı slottaki diğerleri otomatik red | R: `redGerekcesiZorunlu_FR06`, `onaylanincaAyniSlottakiDigerTalepOtomatikReddedilir_BR04_FR06`; ST-02 | ✅ |
| FR-07 İptal / erteleme | Gerekçe zorunlu, slot yeniden müsait | R: `ogrenciIkiSaattenAzKalaIptalEdemez_DanismanEdebilir_BR03`, `iptalEdilenSlotTekrarMusaitOlur_FR07` | 🟡 iptal var, erteleme yok (iptal + yeni talep) |
| FR-08 Görüşme notu ve aksiyonlar | Sadece tamamlanan randevuya; aksiyon maddesi tamamlanabilir | R: `notSadeceTamamlananRandevuyaGirilir_FR08`, `ogrenciNotGiremez_BR08`; ST-03 | ✅ |
| FR-09 Görüşme geçmişi | Tarih/durum filtresi; herkes kendi kaydını görür | R: `randevularDurumaGoreFiltrelenir_FR09`, `ogrenciSadeceKendiRandevulariniGorur_FR09` | ✅ |
| FR-10 Proje ve ekip | Başlık zorunlu ve dönemde benzersiz; danışman onayıyla aktif | P: `projeBasligiZorunlu_FR10`, `projeBasligiDonemdeBenzersiz_FR10`, `projesiOlanOgrenciIkinciProjeAcamaz_FR10`, `projeDanismanOnayiylaAktifOlur_FR10`; ST-04 | ✅ |
| FR-11 Görev (aşama) | Danışman açıklama + son tarih ile atar; ilerleme yüzdesi | P: `gorevAciklamasiZorunlu_FR11`, `sadeceProjeninDanismaniGorevAtar_FR11_FR02`, `projeDanismanOnayiylaAktifOlur_FR10` (açıklama geri okunur), `kabulAsamayiTamamlarVeIlerlemeArtar_FR11_FR13`; ST-04 | ✅ |
| FR-12 Teslim | Sadece pdf/docx/zip, en fazla 20 MB | P: `sadeceIzinliDosyaTurleri_FR12`, `yirmiMbUstuDosyaReddedilir_FR12`, `yuklenenDosyaIndirilir_BaskasiIndiremez`; ST-04 | ✅ |
| FR-13 Değerlendirme | Kabul / Revizyon; revizyonda geri bildirim zorunlu; yeni teslim sadece revizyondan sonra | P: `teslimSonrasiDegisiklikSadeceRevizyonla_FR12_FR13`, `kabulAsamayiTamamlarVeIlerlemeArtar_FR11_FR13`; ST-04 | ✅ |
| FR-14 Bildirim | Olay bildirimleri, 24 sa / 3 gün hatırlatma, okundu işareti | R: `talepBeklemedeOlusurVeDanismanaBildirimGider_FR05_FR14`; P: `bildirimOkunduIsaretlenir_FR14`, `ucGunKalaAsamaHatirlatmasiUretilir_FR14` | 🟡 sistem içi var, e-posta yok; 24 sa görüşme hatırlatmasının ayrı testi yok |
| FR-15 Danışman ataması | Tek aktif danışman | P: `birOgrenciyeIkinciAktifDanismanAtanamaz_BR01`; ST-05 | 🟡 tek tek atama var, CSV toplu atama yok |
| FR-16 Raporlama | Sayılar veritabanıyla birebir; danışman sadece kendini görür | P: `raporSayilariVeritabaniylaEslesir_FR16`, `danismanRapordaSadeceKendiniGorur_FR16`; ST-05 | 🟡 CSV (Excel) var, PDF yok |

## 3. İş kuralları

İş kurallarının çoğu **iki katmanda** uygulanır: veritabanı tetikleyicisi/kısıtı (kim yazarsa yazsın bozulamaz) ve API (kullanıcıya anlaşılır hata). Bu yüzden çoğu kuralın hem `RepositoryTests` (doğrudan SQL) hem API testi vardır.

| Kural | Nerede uygulanır | Test(ler) | Durum |
|---|---|---|---|
| BR-01 Dönemde tek aktif danışman | Benzersiz indeks `ux_tek_aktif_danisman` | P: `birOgrenciyeIkinciAktifDanismanAtanamaz_BR01` | ✅ |
| BR-02 Talep en az 24 saat önce | Tetikleyici `fn_randevu_kontrol` | R: `yirmiDortSaattenAzKalanSlotaTalepOlusturulamaz_BR02` | ✅ |
| BR-03 Öğrenci 2 saatten az kala iptal edemez | API (`RandevuController.iptal`) | R: `ogrenciIkiSaattenAzKalaIptalEdemez_DanismanEdebilir_BR03` | ✅ |
| BR-04 Slotta tek onay, diğerleri otomatik red | Tetikleyici `fn_randevu_onay` + indeks `ux_slot_tek_onay` | R: `onaylanincaAyniSlottakiDigerTalepOtomatikReddedilir_BR04_FR06`; D: `ayniSlottaOnaylananDisindakilerOtomatikReddedilir_BR04` | ✅ |
| BR-05 En fazla 2 bekleyen talep | Tetikleyici `fn_randevu_kontrol` | R: `enFazlaIkiBekleyenTalep_BR05` | ✅ |
| BR-06 Ekip 1–2 kişi, aynı danışman | Tetikleyici `fn_ekip_limit` + API | P: `ekipArkadasiAyniDanismanaBagliOlmali_BR06`; D: `projeEkibiEnFazlaIkiKisi_BR06` | ✅ |
| BR-07 Geç teslim işaretlenir; değişiklik sadece revizyonla | Tetikleyici `fn_teslim_gec` + API | P: `zamanindaTeslimGecDegil_SonraGec_BR07`, `teslimSonrasiDegisiklikSadeceRevizyonla_FR12_FR13`; D: `gecTeslimIsaretlenir_BR07` | ✅ |
| BR-08 Not 48 saat içinde, öğrenci düzenleyemez | API | R: `notGorusmedenSonra48SaatIcindeGirilir_BR08`, `ogrenciNotGiremez_BR08` | ✅ |
| BR-09 Slot 15–60 dk, çakışma yok | Kısıtlar `ck_slot_sure`, `ex_slot_cakisma` | R: `slotSuresi15ile60DakikaArasinda_BR09`, `cakisanSlotAcilamaz_BR09` | ✅ |

## 4. İşlevsel olmayan gereksinimler

| Gereksinim | Nasıl doğrulandı | Durum |
|---|---|---|
| NFR-01 Performans (200 kullanıcı, < 2 sn) | Yük testi yapılmadı; 23 Aralık dinamik test raporunda ele alınacak | ⛔ |
| NFR-02 Güvenlik | bcrypt: seed'deki hash ile giriş testleri (`dogruSifreIleGirisRolDoner_FR01`); 30 dk oturum: `server.servlet.session.timeout=30m` (ayar, otomatik testi yok); oturum sabitleme koruması: `cikistanSonraOturumKapanir`. HTTPS yerel ortamda yok | 🟡 |
| NFR-03 Gizlilik / erişim logu | Erişim kısıtı FR-02 testleriyle; not ve dosya okumaları `audit_log` tablosuna yazılır (otomatik testi yok; 20.12.2026'da sistem testinden sonra `audit_log` sorgulandı: `GIRIS`, `RANDEVU_LISTELE`, `ASAMA_EKLE` kayıtları oluşmuş) | 🟡 |
| NFR-04 Kullanılabilirlik (≤ 3 adım, TR/EN) | ST-02: talep giriş sonrası 2 adım (slot seç → konu yaz, gönder). İngilizce arayüz yok | 🟡 |
| NFR-05 Uyumluluk (360 px) | ST-06: Chrome'da 360 px genişlikte yatay kaydırma yok | 🟡 sadece Chrome denendi |
| NFR-06 Güvenilirlik / yedek | Kapsam dışı (yerel kurulum) | ⛔ |
| NFR-07 Bakım (testler her commit'te) | `.github/workflows/ci.yml` her push'ta PostgreSQL 16 açıp `./mvnw verify` çalıştırır. %70 kapsam ölçümü yapılmadı | 🟡 |

## 5. Sistem testleri (tarayıcıda uçtan uca, 20.12.2026)

Ortam: Chrome, `http://localhost:8090`, `reset-db.bat` ile yüklenmiş seed verisi. Hepsi **geçti**.

| No | Senaryo | Adımlar | Beklenen sonuç |
|---|---|---|---|
| ST-01 | Giriş ve rol ekranları | Ali (öğrenci), Emre Olca (danışman), Koordinatör ile sırayla giriş | Her rol sadece kendi sekmelerini görür; yanlış şifrede kırmızı hata ve kalan deneme sayısı |
| ST-02 | Randevu akışı | Ali: Randevu al → slot seç → konu yaz → Talep et. Danışman: Randevu talepleri → Onayla | Talep "Beklemede", danışmana bildirim; onay sonrası "Onaylandı", aynı slottaki diğer talep otomatik reddedilir |
| ST-03 | Görüşme notu | Danışman: onaylı randevu → Tamamlandı → not + aksiyon maddesi yaz. Ali: Randevularım | Ali notu ve aksiyonu görür, düzenleyemez; aksiyonu "Tamamlandı" işaretleyebilir |
| ST-04 | Proje, görev, teslim döngüsü | Mehmet proje açar → danışman onaylar → görev ekler (başlık, açıklama, son tarih) → Mehmet pdf yükler → danışman Revizyon + geri bildirim → Mehmet yeniden yükler → danışman Kabul | Görev açıklamasıyla görünür; ilk teslim ve geri bildirimi korunur; Kabul sonrası görev tamamlanır, ilerleme %100 |
| ST-05 | Koordinatör | Atama ekranında aynı döneme ikinci danışman atanır; Rapor → CSV indir | BR-01 hatası gösterilir; CSV (UTF-8 BOM, `;` ayraçlı, Excel uyumlu) iner, sayılar ekrandakiyle aynı |
| ST-06 | Mobil | Sayfa 360 px genişlikte açılır (koordinatör ekranı) | Yatay kaydırma yok, formlar tek sütun |

Sistem testleri sırasında bulunan hatalar ve düzeltmeleri: [hata_kayitlari.md](hata_kayitlari.md).
