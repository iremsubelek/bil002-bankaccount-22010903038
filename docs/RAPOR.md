# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** İrem Belek  
**Öğrenci No:** 22010903038  
**Tarih:** Aralık 2026  
**Kısım 1 Repo URL (BankAccount):** https://github.com/iremsubelek/bil002-bankaccount-22010903038  
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/iremsubelek/bil002-selenium-22010903038

## Özet

| Kalem | Sonuç |
|---|---|
| Kısım 1 test sayısı | 150 JUnit testi (kara kutu 56, beyaz kutu 21, entegrasyon 41, TDD 3, BDD 29 senaryo) |
| Hata yakalayan (`@hata`) testler | 36 (hepsi beklendiği gibi kırmızı); diğer 114 test yeşil |
| Bulunan hata | 15 (3 Kritik, 7 Yüksek, 4 Orta, 1 Düşük) |
| `service` paketi dal kapsamı | %100 (48/48) |
| Postman (yerel ve canlı servis) | 48 istek, 91 doğrulama: 79 geçti, 12 hata yakaladı |
| JMeter (canlı servis) | ~15.600 istek; bakiye tutarlılığı bozuk (H-15) |
| Kısım 2 (Selenium + Cucumber) | 3 feature, 8 senaryo, 14 çalıştırma, hepsi yeşil |

Testlerin adlandırması: kasıtlı bir hatayı yakalayan her test `@Tag("hata")` (Cucumber'da `@hata`) ile işaretlidir ve başındaki yorumda dayandığı kural ile rapordaki hata numarası yazar (`// EP-02 | R-2.2 | Rapor: H-01`). Gereksinime uygun ama garip görünen davranışlar hata sayılmamıştır.

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları

**Checkstyle** (`mvn checkstyle:check`, hocanın `checkstyle.xml` kuralları, `src/main`): TDD ile eklenen kod dahil **0 ihlal**, BUILD SUCCESS. Pipeline'ın Checkstyle adımı da her push'ta yeşil. SonarQube kullanılmadı.

Checkstyle biçim kurallarını denetler, mantık hatası bulmaz. Bu yüzden `service`, `controller` ve `repository` paketleri ayrıca **elle kod incelemesiyle** (statik test) okundu. Aşağıdaki bulgular kod çalıştırılmadan tespit edildi; her biri daha sonra dinamik bir testle doğrulandı. Satır numaraları teslimdeki koda göredir.

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|---|---|---|---|---|
| 1 | Checkstyle 10.17 | src/main (tümü) | 0 ihlal | — | İsimlendirme, import ve biçim kurallarına uygun |
| 2 | Kod incelemesi | service/AccountService.java:84 | `amount < 0`: 0 TL geçiyor | Orta | R-2.2 `amount <= 0` istiyor → H-01 |
| 3 | Kod incelemesi | service/AccountService.java:44–57 | `createAccount` içinde negatif bakiye kontrolü yok | Yüksek | R-1.4 → H-02 |
| 4 | Kod incelemesi | service/AccountService.java:98–104 | `withdraw` metodunda `requireActive` çağrılmıyor | Yüksek | R-3.3 → H-03 |
| 5 | Kod incelemesi | service/AccountService.java:205 | `amount >= bakiye` tam bakiyeyi reddediyor | Orta | R-3.4 → H-06 |
| 6 | Kod incelemesi | service/AccountService.java:221 | PREMIUM için `>=`, STANDARD için `>` kullanılmış | Orta | R-3.5 tutarsız → H-07 |
| 7 | Kod incelemesi | service/AccountService.java:176 | `longValue()` ve tamsayı bölmesi; yuvarlama yok | Kritik | R-8.3 → H-05 |
| 8 | Kod incelemesi | service/AccountService.java:198 | `validateTransferParties(source, target)`: `target` parametresi hiç kullanılmıyor, aynı hesap kontrolü yok | Yüksek | R-4.3, R-4.4 → H-10, H-11 |
| 9 | Kod incelemesi | service/AccountService.java:138, 160 | `freezeAccount` FROZEN'ı, `closeAccount` bakiyeyi kontrol etmiyor | Kritik | R-5.1, R-7.2 → H-09, H-08 |
| 10 | Kod incelemesi | service/AccountService.java:231 | Numara üretiminde benzersizlik kontrolü yok | Yüksek | R-1.5 → H-12 |
| 11 | Kod incelemesi | service/TransactionService.java:42 | Günlük toplam tarihe göre süzülmüyor | Yüksek | Bölüm 3, G-6 → H-13 |
| 12 | Kod incelemesi | service/AccountService.java (deposit/withdraw) | Ret durumunda FAILED kaydı yazan kod yok | Düşük | R-2.7, R-3.8 → H-04 |
| 13 | Kod incelemesi | controller/AccountController.java:56 | `orElse(ResponseEntity.ok(null))` 404 yerine 200 döndürüyor | Orta | R-10.2 → H-14 |
| 14 | Kod incelemesi | service/AccountService.java (oku-değiştir-yaz) | Bakiye güncellemesinde kilit veya sürüm alanı yok | Kritik | Eşzamanlılıkta kayıp güncelleme riski → H-15 |

---

## 2. Kara Kutu Test Vakaları

Beklenen değerler yalnızca `docs/GEREKSINIMLER.md` belgesinden alınmıştır. Testler `src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java` dosyasındadır; **56 test** (EP 21, BVA 14, karar tablosu 10, durum geçişi 11). 39'u yeşil, 17'si hata yakalıyor. Her test kendi hesabını açar, testler birbirine bağımlı değildir.

Beklenen değerlerin tamamı gereksinim belgesinden türetildi; her testin başındaki yorumda dayandığı kural kodu yazılıdır (örn. `// BVA-09 | R-3.4 | Rapor: H-06`).

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test metodu | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|
| EP-01 | `deposit_gecerliMiktar_basarili` | STANDARD, bakiye 1.000; 500 TL yatır | Bakiye 1.500; DEPOSIT/SUCCESS kaydı (R-2.5, R-2.6) | Bakiye 1.500; DEPOSIT/SUCCESS kaydı | ✔ |
| EP-02 | `deposit_sifirMiktar_reddedilmeli` | 0 TL yatır | Reddedilir, bakiye 1.000 (R-2.2) | Kabul edildi, hata yok | ✘ |
| EP-03 | `deposit_negatifMiktar_reddedilmeli` | -50 TL yatır | Reddedilir, bakiye 1.000 (R-2.2, G-4) | Reddedilir, bakiye 1.000 | ✔ |
| EP-04 | `deposit_dondurulmusHesap_reddedilmeli` | FROZEN hesaba 100 TL | Durum hatası, bakiye değişmez (R-2.3) | Durum hatası, bakiye değişmez | ✔ |
| EP-05 | `deposit_kapaliHesap_reddedilmeli` | CLOSED hesaba 100 TL | Durum hatası (R-2.3) | Durum hatası | ✔ |
| EP-06 | `deposit_olmayanHesap_bulunamadi` | Olmayan hesap 0000000000 | Hesap bulunamadı (R-2.1) | Hesap bulunamadı | ✔ |
| EP-07 | `createAccount_gecerliBilgiler_aktifHesapAcilir` | Geçerli ad, STANDARD, 1.000 | 10 haneli numara, ACTIVE, işlem kaydı yok (R-1.5–R-1.7) | 10 haneli numara, ACTIVE, işlem kaydı yok | ✔ |
| EP-08 | `createAccount_gecersizAd_reddedilmeli` | Ad: null, "", "   " | Üçü de reddedilir (R-1.1) | Üçü de reddedilir | ✔ |
| EP-09 | `createAccount_gecersizTur_reddedilmeli` | Tür: null, GOLD, standard | Üçü de reddedilir (R-1.2) | Üçü de reddedilir | ✔ |
| EP-10 | `createAccount_bakiyeVerilmezse_sifirKabulEdilir` | initialBalance verilmez | Bakiye 0 (R-1.3) | Bakiye 0 | ✔ |
| EP-11 | `createAccount_negatifBakiye_reddedilmeli` | initialBalance = -100 | Reddedilir (R-1.4) | Hesap açıldı | ✘ |
| EP-12 | `withdraw_gecerliMiktar_basarili` | Bakiye 1.000; 300 TL çek | Bakiye 700; WITHDRAWAL/SUCCESS (R-3.6, R-3.7) | Bakiye 700; WITHDRAWAL/SUCCESS | ✔ |
| EP-13 | `withdraw_sifirVeNegatif_reddedilmeli` | 0 ve -1 TL çek | İkisi de reddedilir (R-3.2) | İkisi de reddedilir | ✔ |
| EP-14 | `withdraw_dondurulmusHesap_reddedilmeli` | FROZEN hesaptan 100 TL | Durum hatası, bakiye 1.000 (R-3.3) | Para çekildi | ✘ |
| EP-15 | `withdraw_kapaliHesap_durumHatasiVermeli` | CLOSED hesaptan 100 TL | Durum hatası (R-3.3, Bölüm 7) | "Yetersiz bakiye" hatası | ✘ |
| EP-16 | `deposit_reddedilince_failedKaydiOlusmali` | -50 TL yatırma denemesi | 1 adet DEPOSIT/FAILED kaydı (R-2.7) | FAILED kaydı yok (0) | ✘ |
| EP-17 | `withdraw_reddedilince_failedKaydiOlusmali` | Bakiye 1.000; 1.500 TL çekme denemesi | 1 adet WITHDRAWAL/FAILED kaydı (R-3.8) | FAILED kaydı yok (0) | ✘ |
| EP-18 | `interest_tamSayiSonuc_dogruHesaplanir` | STANDARD 12.000 TL faiz | 12.030,00 (R-8.3) | 12.030,00 | ✔ |
| EP-19 | `interest_standartKurusluSonuc_dogruHesaplanmali` | STANDARD 1.000 TL faiz | 1.002,50 (R-8.3) | 1.002,00 | ✘ |
| EP-20 | `interest_premiumKurusluSonuc_dogruHesaplanmali` | PREMIUM 2.500,50 TL faiz | 2.510,92 (R-8.3) | 2.510,50 | ✘ |
| EP-21 | `interest_dondurulmusHesap_reddedilmeli` | FROZEN hesaba faiz | Durum hatası (R-8.1) | Durum hatası | ✔ |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Test metodu | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|---|---|
| BVA-01 | `deposit_sifirTL_sinirDegeri` | Yatırma tutarı | > 0 (alt sınır) | 0 | Reddedilir (R-2.2) | Kabul edildi | ✘ |
| BVA-02 | `deposit_birKurus_minimumGecerli` | Yatırma tutarı | > 0 (alt sınır) | 0,01 | Kabul, bakiye 1.000,01 (G-1) | Kabul, bakiye 1.000,01 | ✔ |
| BVA-03 | `deposit_standartMaksimum_10000TL` | STANDARD tek seferlik yatırma | 10.000 | 10.000 | Kabul (R-2.4) | Kabul | ✔ |
| BVA-04 | `deposit_standartMaksimumuAsan_10001TL` | STANDARD tek seferlik yatırma | 10.000 | 10.001 | Limit hatası (R-2.4) | Limit hatası | ✔ |
| BVA-05 | `deposit_standartLimitinBirKurusUstu_reddedilmeli` | STANDARD tek seferlik yatırma | 10.000 | 10.000,01 | Limit hatası (R-2.4) | Limit hatası | ✔ |
| BVA-06 | `deposit_premiumMaksimum_50000TL` | PREMIUM tek seferlik yatırma | 50.000 | 50.000 | Kabul (R-2.4) | Kabul | ✔ |
| BVA-07 | `deposit_premiumLimitinBirKurusUstu_reddedilmeli` | PREMIUM tek seferlik yatırma | 50.000 | 50.000,01 | Limit hatası (R-2.4) | Limit hatası | ✔ |
| BVA-08 | `withdraw_bakiyeninBirKurusAlti_cekilebilir` | Çekim / bakiye (100) | Bakiye | 99,99 | Kabul, kalan 0,01 (R-3.4) | Kabul, kalan 0,01 | ✔ |
| BVA-09 | `withdraw_tamBakiye_cekilebilmeli` | Çekim / bakiye (100) | Bakiye | 100 | Kabul, kalan 0 (R-3.4) | "Yetersiz bakiye" hatası | ✘ |
| BVA-10 | `withdraw_bakiyedenFazla_reddedilmeli` | Çekim / bakiye (100) | Bakiye | 100,01 | Yetersiz bakiye (R-3.4) | Yetersiz bakiye | ✔ |
| BVA-11 | `withdraw_standartGunlukLimit_tam5000TL` | STANDARD günlük çekim toplamı | 5.000 | 3.000 + 2.000 | Kabul (R-3.5, Bölüm 3) | Kabul | ✔ |
| BVA-12 | `withdraw_standartGunlukLimitiAsan_reddedilmeli` | STANDARD günlük çekim toplamı | 5.000 | 5.000 + 0,01 | Limit hatası (R-3.5) | Limit hatası | ✔ |
| BVA-13 | `withdraw_premiumGunlukLimit_tam20000TL` | PREMIUM günlük çekim toplamı | 20.000 | 20.000 | Kabul (R-3.5, Bölüm 3) | Limit hatası | ✘ |
| BVA-14 | `withdraw_premiumGunlukLimitiAsan_reddedilmeli` | PREMIUM günlük çekim toplamı | 20.000 | 20.000,01 | Limit hatası (R-3.5) | Limit hatası | ✔ |

### 2.3 Karar Tablosu

#### 2.3.1 Transfer kuralları

Transfer kuralları (R-4.1–R-4.5). E = evet, H = hayır, ‘=’ bakiye tutara eşit, – = önemsiz (bu koşula gelinmeden karar verilir).

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 |
|---|---|---|---|---|---|---|---|---|---|
| **Koşul:** Her iki hesap mevcut (R-4.2) | E | E | E | E | E | E | E | H | E |
| Tutar > 0 (R-4.1) | E | E | E | E | E | E | E | - | H |
| Kaynak ACTIVE (R-4.3) | E | E | H | E | E | E | E | - | - |
| Hedef ACTIVE (R-4.3) | E | E | E | H | H | - | E | - | - |
| Kaynak ≠ hedef (R-4.4) | E | E | E | E | E | H | E | - | - |
| Bakiye ≥ tutar (R-4.5) | E | = | - | - | - | - | H | - | - |
| **Eylem:** beklenen | Transfer yapılır | Transfer yapılır | Reddedilir (durum) | Reddedilir (durum) | Reddedilir (durum) | Reddedilir (geçersiz istek) | Reddedilir (yetersiz bakiye) | Hesap bulunamadı | Reddedilir (geçersiz istek) |
| Test ID | KT-01 | KT-07 | KT-02 | KT-03 | KT-04 | KT-05 | KT-06 | KT-08 | KT-09 |
| Gerçekleşen | Transfer yapılır | Transfer yapılır | Reddedilir (durum) | Transfer yapıldı | Transfer yapıldı | Kabul edildi | Reddedilir (yetersiz bakiye) | Hesap bulunamadı | Reddedilir (geçersiz istek) |
| Sonuç | ✔ | ✔ | ✔ | ✘ | ✘ | ✘ | ✔ | ✔ | ✔ |

| Test ID | Test metodu |
|---|---|
| KT-01 | `transfer_ikisiDeAktif_basarili` |
| KT-07 | `transfer_tamBakiye_basarili` |
| KT-02 | `transfer_kaynakDondurulmus_reddedilmeli` |
| KT-03 | `transfer_hedefDondurulmus_reddedilmeli` |
| KT-04 | `transfer_hedefKapali_reddedilmeli` |
| KT-05 | `transfer_ayniHesap_reddedilmeli` |
| KT-06 | `transfer_yetersizBakiye_reddedilmeli` |
| KT-08 | `transfer_olmayanHesap_bulunamadi` |
| KT-09 | `transfer_sifirTutar_reddedilmeli` |
| KT-10 | `transfer_gunlukCekimLimitineDahilDegil` |

#### 2.3.2 Karar Tablosu: Limit Kuralları (hesap türü × tutar)

Bölüm 3'teki limitler. Tutar sütunu limite göre konumu gösterir: ‘=’ limit, ‘>’ limit (bir kuruş üstü).

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 | L9 | L10 |
|---|---|---|---|---|---|---|---|---|---|---|
| **Koşul:** Hesap türü | STANDARD | STANDARD | PREMIUM | PREMIUM | STANDARD / PREMIUM | STANDARD | STANDARD | PREMIUM | PREMIUM | STANDARD |
| İşlem | Tek seferlik yatırma | Tek seferlik yatırma | Tek seferlik yatırma | Tek seferlik yatırma | Tek seferlik yatırma | Günlük çekim toplamı | Günlük çekim toplamı | Günlük çekim toplamı | Günlük çekim toplamı | Transfer sonrası çekim |
| Tutar | 10.000 (=) | 10.000,01 (>) | 50.000 (=) | 50.000,01 (>) | 20.000 (S için >, P için <) | 5.000 (=) | 5.000,01 (>) | 20.000 (=) | 20.000,01 (>) | 6.000 transfer + 5.000 çekim |
| **Eylem:** beklenen | Kabul | Reddedilir (422) | Kabul | Reddedilir (422) | S reddedilir, P kabul | Kabul | Reddedilir (422) | Kabul | Reddedilir (422) | Kabul (transfer limite sayılmaz, R-4.8) |
| Test ID | BVA-03 | BVA-05 | BVA-06 | BVA-07 | WB-08 | BVA-11 | BVA-12 | BVA-13 | BVA-14 | KT-10 |
| Gerçekleşen | Kabul | Reddedilir (422) | Kabul | Reddedilir (422) | S reddedilir, P kabul | Kabul | Reddedilir (422) | Reddedildi (422) | Reddedilir (422) | Kabul (transfer limite sayılmaz, R-4.8) |
| Sonuç | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✘ H-07 | ✔ | ✔ |

KT-10 limit kuralını dener (R-4.8): 6.000 TL transfer yapılan STANDARD hesaptan aynı gün 5.000 TL daha çekilebilmelidir, çünkü transfer günlük çekim limitine sayılmaz. Sonuç: ✔.

### 2.4 Durum Geçiş Tablosu

Gereksinimler §4.2 tablosunun 11 satırının tamamı test edildi.

| Test ID | Test metodu | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---|---|---|---|---|---|---|
| ST-01 | `hesap_aktiftenDonduruldu` | ACTIVE | freeze | FROZEN | FROZEN | ✔ |
| ST-02 | `hesap_aktifHesapCozulemez` | ACTIVE | unfreeze | Reddedilir, ACTIVE kalır | Reddedilir, ACTIVE kalır | ✔ |
| ST-03 | `hesap_aktiftenKapali` | ACTIVE (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-04 | `hesap_aktifBakiyeliHesapKapatilamaz` | ACTIVE (bakiye 1.000) | close | Reddedilir, ACTIVE kalır | CLOSED | ✘ |
| ST-05 | `hesap_dondurulmusHesapTekrarDondurulamaz` | FROZEN | freeze | Reddedilir | Kabul edildi, hata yok | ✘ |
| ST-06 | `hesap_donduruldutanAktife` | FROZEN | unfreeze | ACTIVE, bakiye değişmez | ACTIVE, bakiye değişmez | ✔ |
| ST-07 | `hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | FROZEN (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-08 | `hesap_dondurulmusBakiyeliHesapKapatilamaz` | FROZEN (bakiye 1.000) | close | Reddedilir, FROZEN kalır | CLOSED | ✘ |
| ST-09 | `hesap_kapaliHesapDondurulamaz` | CLOSED | freeze | Reddedilir, CLOSED kalır | Reddedilir, CLOSED kalır | ✔ |
| ST-10 | `hesap_kapaliHesapYenidenAcilamaz` | CLOSED | unfreeze | Reddedilir, CLOSED kalır | Reddedilir, CLOSED kalır | ✔ |
| ST-11 | `hesap_kapaliHesapTekrarKapatilamaz` | CLOSED | close | Reddedilir, CLOSED kalır | Reddedilir, CLOSED kalır | ✔ |

---

## 3. Beyaz Kutu Test Sonuçları

Testler: `src/test/java/tr/edu/sakarya/bil002/whitebox/AccountServiceWhiteBoxTest.java`, **21 test** (18 yeşil, 3 hata yakalıyor). Kapsama verisi: [`docs/kapsama/jacoco.csv`](kapsama/jacoco.csv).

![JaCoCo service paketi](img/jacoco-service.png)

- **Branch Coverage (service paketi):** %100 (48/48 dal)
- **Statement Coverage (service paketi):** %100 (`AccountService` 108/108 satır, 561/561 komut; `TransactionService` 14/14 satır)

**Kapsanamayan dal yok.** `TransactionService` içinde hiç `if` olmadığı için dal sayısı 0/0 görünür; satırlarının tamamı çalıştırılmıştır. Günlük limit testinde bir gün beklememek için veritabanına dünün tarihiyle kayıt eklendi (WB-13). Numara çakışmasını üretmek için rastgele sayı üreteci, test içinde sırayla aynı değeri veren bir sınıfla değiştirildi (WB-04).

| # | Metot | Dal (koşul) | Test Metodu | Kapsandı mı? | Sonuç |
|---|---|---|---|---|---|
| WB-01 | createAccount | ownerName == null ∥ isBlank(): D, D, Y | `createAccount_adKosulu_tumDallar` | Evet | ✔ |
| WB-02 | createAccount | Tür STANDARD / PREMIUM / diğer | `createAccount_turKosulu_tumDallar` | Evet | ✔ |
| WB-03 | createAccount | initialBalance != null ? : (iki dal) | `createAccount_bakiyeTernary_ikiDal` | Evet | ✔ |
| WB-04 | generateAccountNumber | Üretilen numara kullanımda mı? (kontrol yok) | `createAccount_numaraCakisirsa_yeniNumaraUretmeli` | Evet | ✘ H-12 |
| WB-05 | getAccount / findAccount | orElseThrow: bulundu / bulunamadı | `hesapSorgulama_bulunanVeBulunmayan` | Evet | ✔ |
| WB-06 | deposit | amount == null ∥ amount < 0: D, D | `deposit_tutarKosulu_nullVeNegatif` | Evet | ✔ |
| WB-07 | requireActive | status != ACTIVE: D, Y | `deposit_requireActive_ikiDal` | Evet | ✔ |
| WB-08 | checkDepositLimit | Tür ternary'si ve amount > limit: D, Y | `deposit_limitTernary_turuneGoreDegisir` | Evet | ✔ |
| WB-09 | withdraw | amount == null ∥ amount <= 0: D, D | `withdraw_tutarKosulu_nullVeSifir` | Evet | ✔ |
| WB-10 | ensureSufficientBalance | amount >= bakiye: D, Y | `withdraw_yeterliBakiyeKosulu_ikiDal` | Evet | ✔ |
| WB-11 | checkDailyWithdrawalLimit | STANDARD dalı, total > 5.000: Y, D | `withdraw_gunlukLimitKontrol_standart` | Evet | ✔ |
| WB-12 | checkDailyWithdrawalLimit | PREMIUM dalı, total >= 20.000: Y, D | `withdraw_gunlukLimitKontrol_premium` | Evet | ✔ |
| WB-13 | getDailyWithdrawalTotal | Tarih filtresi (yok): dünkü çekim | `withdraw_dunkuCekim_bugunkuLimiteSayilmamali` | Evet | ✘ H-13 |
| WB-14 | transfer | amount == null ∥ amount <= 0: D, D | `transfer_tutarKosulu_nullVeNegatif` | Evet | ✔ |
| WB-15 | validateTransferParties, transfer | Kaynak ACTIVE değil: D, Y; bakiye < tutar: D, Y | `transfer_kaynakDurumuVeBakiye_tumDallar` | Evet | ✔ |
| WB-16 | freeze / unfreeze / close | CLOSED mı, FROZEN değil mi, CLOSED mı: D, Y | `durumMetotlari_herKosulunIkiDali` | Evet | ✔ |
| WB-17 | calculateInterest | Oran ternary'si: STANDARD | `calculateInterest_standartHesap_dogruFaiz` | Evet | ✔ |
| WB-18 | calculateInterest | Oran ternary'si: PREMIUM | `calculateInterest_premiumHesap_dogruFaiz` | Evet | ✔ |
| WB-19 | calculateInterest | longValue() ve tamsayı bölmesi | `calculateInterest_tamsayiBolmesi_faiziSifirlamamali` | Evet | ✘ H-05 |
| WB-20 | TransactionService.getDailyWithdrawalTotal | SUCCESS + WITHDRAWAL filtresi | `gunlukToplam_yalnizcaBasariliCekimleriSayar` | Evet | ✔ |
| WB-21 | getTransactionHistory | Boş liste / sıralı liste | `islemGecmisi_yenidenEskiyeSirali` | Evet | ✔ |

---

## 4. TDD Uygulaması

- **Özellik:** Hesap sahibine göre arama, `GET /api/accounts?owner=Ayşe`. Kurallar: aranan metin adın içinde geçiyorsa hesap gelir (büyük/küçük harf duyarlı); eşleşme yoksa 200 ve boş liste döner; `owner` verilmezse eskisi gibi tüm hesaplar listelenir.
- **Test dosyası:** `src/test/java/tr/edu/sakarya/bil002/tdd/HesapAramaTest.java` (3 test: `arama_adiIcerenHesaplariGetirir`, `arama_eslesmeYoksa_bosListeDoner`, `ownerVerilmezse_tumHesaplarListelenir`).

**Kırmızı (Red):** Özellik yokken uygulama `owner` parametresini görmezden gelip bütün hesapları döndürdü. 3 testin 2'si kırmızı, üçüncüsü (eski davranışı koruma) yeşildi:

```
[ERROR] HesapAramaTest.arama_adiIcerenHesaplariGetirir:46 JSON path "$[*].accountNumber"
Expected: iterable with items ["5380667377", "3638869902"] in any order
     but: no match for: "1157542223"
[ERROR] HesapAramaTest.arama_eslesmeYoksa_bosListeDoner:55 JSON path "$"
Expected: a collection with size <0>
     but: collection size was <4>
[ERROR] Tests run: 3, Failures: 2, Errors: 0, Skipped: 0
```

**Yeşil (Green):** Testi geçiren en küçük değişiklik: `AccountService.findByOwner` bütün hesapları alıp Java'da ada göre süzüyor; `AccountController` içine `@GetMapping(params = "owner")` ile yeni bir uç eklendi. Sonuç: `Tests run: 3, Failures: 0`.

**Yeniden düzenleme (Refactor):** Süzme işi veritabanına taşındı: `AccountRepository.findByOwnerNameContaining` (Spring Data sorgusu) eklendi, servis bu metodu çağırıyor. Böylece bütün tablo belleğe çekilmiyor. Davranış değişmedi; 3 TDD testi ve diğer bütün testler değişiklikten sonra da aynı sonucu verdi, Checkstyle temiz.

`src/main` altındaki değişiklik yalnızca 14 satır eklemedir; mevcut hiçbir satır değiştirilmedi veya silinmedi.

**İlgili commit'ler:**

| Adım | Commit | Mesaj |
|---|---|---|
| Red | `9d7ef78` | test(red): hesap sahibine gore arama icin basarisiz test |
| Green | `035f725` | feat(green): hesap sahibine gore arama endpoint'i |
| Refactor | `a5ea69f` | refactor: hesap aramasini veritabani sorgusuna tasi |

---

## 5. BDD Senaryoları

Feature dosyaları `src/test/resources/features/`, adımlar `tr.edu.sakarya.bil002.bdd.HesapIslemleriAdimlari` sınıfında (hocanın `ParaYatirmaAdimlari` sınıfındaki adımlar tekrar tanımlanmadı). Senaryolar iş diliyle yazıldı; *When* adımları hatayı saklar, işlemin başarılı mı reddedilmiş mi olduğuna *Then* adımları karar verir. Senaryo sayısı "senaryo (çalıştırma)" biçimindedir; Scenario Outline'ların her Examples satırı ayrı çalışır.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|---|---|---|---|
| `para_cekme.feature` | 4 (6) | Normal çekim (Outline: STANDARD/PREMIUM), tam bakiye, bakiyeden fazla (Outline), dondurulmuş hesap | 4 ✔, 2 ✘ (H-06, H-03) |
| `transfer.feature` | 4 (4) | Background ile iki hesap; başarılı transfer, yetersiz bakiye, dondurulmuş alıcı, aynı hesap | 2 ✔, 2 ✘ (H-10, H-11) |
| `hesap_durumu.feature` | 4 (4) | Dondurmayı kaldırma, boş hesabı kapatma, bakiyeli hesabı kapatma, kapalı hesabı yeniden açma | 3 ✔, 1 ✘ (H-08) |
| `hesap_acma.feature` | 4 (7) | Geçerli bilgiler (Outline, 0 TL dahil), olmayan tür (Outline: EURO, GOLD, standard), boş ad, eksi bakiye | 6 ✔, 1 ✘ (H-02) |
| `faiz.feature` | 3 (6) | Türe göre faiz (Outline: 1.200 → 1.203 / 1.205, 0 TL), kuruşlar (Outline), dondurulmuş hesap | 4 ✔, 2 ✘ (H-05) |
| `ornek_senaryo.feature` (hocanın örneği) | 2 (2) | Para yatırma | 2 ✔ |
| **Toplam** | **21 (29)** |  | **21 ✔, 8 ✘** |

---

## 6. Entegrasyon ve API Testleri

### 6.1 MockMvc entegrasyon testleri

`src/test/java/tr/edu/sakarya/bil002/integration/AccountControllerIntegrationTest.java`: **41 test**, her uç için en az bir başarılı ve bir hatalı istek. Hata yanıtlarında HTTP kodunun yanı sıra Bölüm 7 gövdesinin alanları (`timestamp`, `status`, `error`, `message`, `path`) da doğrulanır. 33 yeşil, 8 hata yakalıyor.

| Test ID | Test metodu | Metot | Endpoint | Durum | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---|---|---|---|---|---|---|---|
| API-01 | `createAccount_gecerliIstek_201Donmeli` | POST | `/api/accounts` | Geçerli hesap | 201 | 201 | ✔ |
| API-02 | `createAccount_gecersizTur_400Donmeli` | POST | `/api/accounts` | Tür GOLD | 400 | 400 | ✔ |
| API-03 | `createAccount_bozukJson_400Donmeli` | POST | `/api/accounts` | Bozuk JSON | 400 | 400 | ✔ |
| API-04 | `createAccount_negatifBakiye_400Donmeli` | POST | `/api/accounts` | initialBalance -1 | 400 | 201 | ✘ |
| API-05 | `getAllAccounts_acilanHesabiListeler` | GET | `/api/accounts` | Liste | 200 | 200 | ✔ |
| API-06 | `getAllAccounts_desteklenmeyenMetot_405Donmeli` | DELETE | `/api/accounts` | Tanımsız metot | 405 | 405 | ✔ |
| API-07 | `getAccount_mevcutHesap_200Donmeli` | GET | `/api/accounts/{no}` | Mevcut hesap | 200 | 200 | ✔ |
| API-08 | `getAccount_bulunamayan_404Donmeli` | GET | `/api/accounts/{no}` | Olmayan hesap | 404 | 200 | ✘ |
| API-09 | `deposit_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/deposit` | 500 TL | 200 | 200 | ✔ |
| API-10 | `deposit_eksikTutar_400Donmeli` | POST | `/api/accounts/{no}/deposit` | Boş gövde {} | 400 | 400 | ✔ |
| API-11 | `deposit_sifirTutar_400Donmeli` | POST | `/api/accounts/{no}/deposit` | 0 TL | 400 | 200 | ✘ |
| API-12 | `deposit_olmayanHesap_404Donmeli` | POST | `/api/accounts/{no}/deposit` | Olmayan hesap | 404 | 404 | ✔ |
| API-13 | `deposit_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/deposit` | FROZEN hesap | 409 | 409 | ✔ |
| API-14 | `deposit_limitUstu_422Donmeli` | POST | `/api/accounts/{no}/deposit` | 10.000,01 TL | 422 | 422 | ✔ |
| API-15 | `withdraw_gecerliTutar_200Donmeli` | POST | `/api/accounts/{no}/withdraw` | 200 TL | 200 | 200 | ✔ |
| API-16 | `withdraw_negatifTutar_400Donmeli` | POST | `/api/accounts/{no}/withdraw` | -5 TL | 400 | 400 | ✔ |
| API-17 | `withdraw_olmayanHesap_404Donmeli` | POST | `/api/accounts/{no}/withdraw` | Olmayan hesap | 404 | 404 | ✔ |
| API-18 | `withdraw_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/withdraw` | FROZEN hesap | 409 | 200 | ✘ |
| API-19 | `withdraw_yetersizBakiye_422Donmeli` | POST | `/api/accounts/{no}/withdraw` | Bakiye + 0,01 | 422 | 422 | ✔ |
| API-20 | `withdraw_gunlukLimitUstu_422Donmeli` | POST | `/api/accounts/{no}/withdraw` | 5.000,01 TL | 422 | 422 | ✔ |
| API-21 | `freeze_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/freeze` | ACTIVE hesap | 200 | 200 | ✔ |
| API-22 | `freeze_olmayanHesap_404Donmeli` | POST | `/api/accounts/{no}/freeze` | Olmayan hesap | 404 | 404 | ✔ |
| API-23 | `freeze_zatenDondurulmus_409Donmeli` | POST | `/api/accounts/{no}/freeze` | FROZEN hesap | 409 | 200 | ✘ |
| API-24 | `unfreeze_dondurulmusHesap_200Donmeli` | POST | `/api/accounts/{no}/unfreeze` | FROZEN hesap | 200 | 200 | ✔ |
| API-25 | `unfreeze_aktifHesap_409Donmeli` | POST | `/api/accounts/{no}/unfreeze` | ACTIVE hesap | 409 | 409 | ✔ |
| API-26 | `close_sifirBakiye_200Donmeli` | POST | `/api/accounts/{no}/close` | Bakiye 0 | 200 | 200 | ✔ |
| API-27 | `close_zatenKapali_409Donmeli` | POST | `/api/accounts/{no}/close` | CLOSED hesap | 409 | 409 | ✔ |
| API-28 | `close_bakiyeliHesap_409Donmeli` | POST | `/api/accounts/{no}/close` | Bakiye 1.000 | 409 | 200 | ✘ |
| API-29 | `interest_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/interest` | 1.200 TL | 200 | 200 | ✔ |
| API-30 | `interest_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/interest` | FROZEN hesap | 409 | 409 | ✔ |
| API-31 | `transactions_yenidenEskiye_200Donmeli` | GET | `/api/accounts/{no}/transactions` | 2 işlem | 200 | 200 | ✔ |
| API-32 | `transactions_olmayanHesap_404Donmeli` | GET | `/api/accounts/{no}/transactions` | Olmayan hesap | 404 | 404 | ✔ |
| API-33 | `transactionsAlternatifYol_200Donmeli` | GET | `/api/transactions/{no}` | 2 işlem | 200 | 200 | ✔ |
| API-34 | `transactionsAlternatifYol_olmayanHesap_404Donmeli` | GET | `/api/transactions/{no}` | Olmayan hesap | 404 | 404 | ✔ |
| API-35 | `transfer_gecerliIstek_200Donmeli` | POST | `/api/transactions/transfer` | 250 TL | 200 | 200 | ✔ |
| API-36 | `transfer_eksikAlan_400Donmeli` | POST | `/api/transactions/transfer` | Hesaplar eksik | 400 | 400 | ✔ |
| API-37 | `transfer_ayniHesap_400Donmeli` | POST | `/api/transactions/transfer` | Aynı hesap | 400 | 200 | ✘ |
| API-38 | `transfer_olmayanHedef_404Donmeli` | POST | `/api/transactions/transfer` | Olmayan hedef | 404 | 404 | ✔ |
| API-39 | `transfer_kaynakDondurulmus_409Donmeli` | POST | `/api/transactions/transfer` | Kaynak FROZEN | 409 | 409 | ✔ |
| API-40 | `transfer_hedefDondurulmus_409Donmeli` | POST | `/api/transactions/transfer` | Hedef FROZEN | 409 | 200 | ✘ |
| API-41 | `transfer_yetersizBakiye_422Donmeli` | POST | `/api/transactions/transfer` | Bakiye + 0,01 | 422 | 422 | ✔ |

### 6.2 Postman koleksiyonu

Koleksiyon: [`docs/postman/bankaccount.postman_collection.json`](postman/bankaccount.postman_collection.json), yerel ortam: `BIL002-Yerel.postman_environment.json`. **48 istek, 91 `pm.test` doğrulaması.** "Hesap aç" isteği dönen numarayı `hesapNo` ortam değişkenine yazar, sonraki istekler bunu kullanır; `baseUrl` değiştirilerek aynı koleksiyon canlı serviste çalışır. Canlı ortam dosyası (`BIL002-Canli.postman_environment.json`) repoda token yerine `TOKEN_BURAYA` yer tutucusuyla durur; gerçek token yalnızca yerel Postman'de girilir.

| Klasör | İstek | İçerik | Sonuç |
|---|---|---|---|
| 1 - Başarılı akış | 16 | Hesap aç, sorgula, yatır, çek, transfer, iki işlem geçmişi yolu, dondur/çöz, faiz, kapat | ✔ |
| 2 - Reddedilen istekler | 20 | 400, 404, 409, 422 durumları; sondaki istek reddedilen işlemlerin bakiyeyi değiştirmediğini doğrular (G-4) | ✔ |
| 3 - Hata yakalayan istekler | 12 | H-01–H-11 ve H-14; her istek kendi hesabını hazırlık betiğiyle açar | 12 ✘ (beklenen) |

| Ortam | Geçen | Hata yakalayan | Errors |
|---|---|---|---|
| Yerel (`localhost:8080`) | 79 | 12 | 0 |
| Canlı servis (lab.mykucukkara.com) | 79 | 12 | 0 |

![Postman yerel sonuç 1](img/postman-yerel-1.png)
![Postman yerel sonuç 2](img/postman-yerel-2.png)
![Postman yerel sonuç 3](img/postman-yerel-3.png)

### 6.3 Canlı Servis Kabul ve Keşif Testi

Postman koleksiyonu, sunucudaki canlı servise yalnızca API üzerinden aynen uygulandı (her senaryo kendi hesabını açar). Sonuç yerel çalıştırmayla birebir aynı çıktı: 12 hatanın (H-01–H-11, H-14) hepsi canlı serviste de yeniden üretildi. Her birinin kuralı, adımları ve beklenen/gerçekleşen sonucu Bölüm 9'dadır.

![Postman canlı servis özeti](img/postman-canli.png)

**Yalnızca canlı servis ve eşzamanlılık altında bulunan hata: H-15.** Tek tek istek atan hiçbir test (JUnit, MockMvc, Postman) bunu göremedi; ancak çok sayıda istek aynı anda gönderildiğinde ortaya çıktı (Bölüm 7).

---

## 7. Performans Testi Sonuçları

Plan: [`performans/bankaccount-yuk-testi.jmx`](../performans/bankaccount-yuk-testi.jmx), sonuçlar: [`performans/sonuclar/`](../performans/sonuclar/) (CSV ve HTML rapor). Canlı servise karşı 10.12.2026'da çalıştırıldı. Token dosyada yoktur, çalıştırırken `-JonEk=/s/<TOKEN>` ile verilir.

- **Senaryo 1:** 50 eşzamanlı kullanıcı, 60 sn, aynı hesaba 1 TL yatırma + bakiye sorgulama (istekler arası 100 ms).
- **Senaryo 2:** 20 eşzamanlı kullanıcı, 30 sn, aynı iki hesap arasında karşılıklı 1 TL transfer.
- **Tutarlılık kontrolü:** Test sonunda tek bir kullanıcı, bakiyeleri işlem kayıtlarıyla karşılaştırır (JSR223 doğrulaması).

| Senaryo | Kullanıcı Sayısı | İstek | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---|---|---|---|---|---|---|
| 01 Para yatır | 50 | 6.451 | 119 | 134 | 107 | 0 |
| 02 Bakiye sorgula | 50 | 6.429 | 115 | 128 | 108 | 0 |
| 03 Transfer A → B | 20 | 1.344 | 112 | 120 | 45 | 1,0 |
| 04 Transfer B → A | 20 | 1.330 | 112 | 117 | 45 | 2,4 |

![JMeter Statistics](img/jmeter-statistics.png)

HTML raporu 1 saniyelik aralıkla üretildi (`-Jjmeter.reportgenerator.overall_granularity=1000`); varsayılan 1 dakikalık aralık, yaklaşık 1,5 dakikalık testte grafikleri iki noktaya indiriyordu.

![Yanıt süresi - zaman](img/jmeter-yanit-sureleri.png)

![Saniyedeki işlem sayısı](img/jmeter-tps.png)

| Tutarlılık kontrolü | Beklenen | Gerçekleşen | Fark |
|---|---|---|---|
| Yatırma: 1.000 + başarılı yatırmalar | 7.451 TL | 5.634 TL | **-1.817 TL** |
| Transfer: A + B | 200.000 TL | 200.004 TL | **+4 TL** |

**Yorum:**

- **Darboğaz:** Bu yükte belirgin bir darboğaz görülmedi. 50 kullanıcıda ortalama yanıt süresi 112–119 ms, 90. persentil 134 ms'nin altında kaldı. Yanıt süresi grafiği test boyunca ~110 ms'de düz seyrediyor; yalnızca 15:41:37 civarında kısa bir sıçrama (~180 ms) ve aynı anda saniyedeki işlem sayısında düşüş var, sistem bir saniye içinde toparlanıyor. Isınma (5 sn) sonrasında yatırma ve sorgu ayrı ayrı saniyede ~110 istekle (toplam ~220) sabit kaldı; transfer senaryosunda her yön ~45 istek/sn. Toplam 15.561 örnek (tablodaki dört senaryo 15.554; kalan 7 örnek hesap açma ve sonuç sorgularıdır), genel hata oranı %0,31 (48 hata): 46'sı aşağıdaki HTTP 500 yanıtları, 2'si bilerek yazılmış tutarlılık doğrulamalarıdır (91 ve 93), yani H-15'i yakalayan doğrulamalar "hata" olarak görünür.
- **Eşzamanlılık bir hataya yol açtı mı? Evet (H-15).** Yatırmalarda hata oranı %0 ve süreler iyi görünse de 6.451 "başarılı" yatırmanın 1.817'si bakiyeye yansımadı. İki istek aynı bakiyeyi aynı anda okuyup ayrı ayrı yazınca biri diğerini eziyor (kayıp güncelleme). Transferde ise toplam para 4 TL arttı; atomiklik (G-5) sağlanmıyor. Yalnızca süre ve hata yüzdesine bakılsaydı test başarılı sanılırdı; bu yüzden plana tutarlılık kontrolü eklendi.
- **Transferlerdeki hatalar:** 2.674 transferin 46'sı (%1,7; A → B 14, B → A 32) HTTP 500 döndü; grafikte bu hatalar transfer süresince dağınık görünüyor, belli bir anda yığılmıyor. Gereksinimlerde 500 "beklenmeyen sunucu hatası" olarak tanımlı olduğu için ayrı bir hata numarası verilmedi. Karşılıklı transferlerin birbirini kilitlemesi (deadlock) olası bir neden olarak düşünülüyor, ancak sunucu günlüğüne erişim olmadığından doğrulanamadı.

---

## 8. CI/CD Pipeline

`.github/workflows/ci.yml` her push'ta (`main`, `develop`) şu adımları çalıştırır: Checkstyle → derleme → `@hata` olmayan testler (geçmek zorunda) → `@hata` testleri (kırmızı olmaları beklenir, `continue-on-error`) → özet → JaCoCo raporu. Teslimdeki son commit'te pipeline yeşildir; README'deki durum rozeti (badge) güncel sonucu gösterir.

Summary sayfasındaki `@hata` özeti (çalışma #11, commit `461e578`): toplam **36**, hatayı yakalayan (kırmızı) **36**, geçen **0**. Bu çalışmadan sonra atılan commit'ler yalnızca rapor, görsel ve README dosyalarını günceller; `src/` altında değişiklik yoktur.

Çalışma sayfasında görünen "1 error: Process completed with exit code 1" notu hata değildir: `@hata` testlerinin kırmızı olması beklenen bir sonuçtur ve bu adım `continue-on-error` ile çalıştığı için çalışmanın durumu **Success** olarak kalır.

![Actions çalışma listesi: #11 (461e578) yeşil, öncesindeki tüm çalışmalar yeşil](img/actions-calisma-listesi.png)

![Actions Summary @hata özeti](img/actions-summary.png)

---

## 9. Bulunan Hatalar

Etki seviyeleri ödev rehberindeki tanıma göredir: Kritik = para kaybı veya yanlış bakiye; Yüksek = iş kuralının atlanması; Orta = sınırda yanlış davranış veya yanlış hata kodu; Düşük = kayıt/log eksiği.

| Hata No | Açıklama | İhlal edilen gereksinim | Hangi Teknikle Bulundu | Etki Seviyesi |
|---|---|---|---|---|
| H-01 | Sıfır TL para yatırma kabul ediliyor. | R-2.2 | EP, BVA, API, statik | Orta |
| H-02 | Negatif başlangıç bakiyesiyle hesap açılabiliyor. | R-1.4 | EP, API, BDD, statik | Yüksek |
| H-03 | Dondurulmuş ve kapalı hesaptan para çekilebiliyor; kapalı hesapta yanlış hata türü dönüyor. | R-3.3, Bölüm 7 | EP, API, BDD, statik | Yüksek |
| H-04 | Reddedilen para yatırma ve çekme denemeleri FAILED olarak kaydedilmiyor. | R-2.7, R-3.8, Bölüm 6 | EP, API, statik | Düşük |
| H-05 | Aylık faizin kuruşları kayboluyor. | R-8.3 | EP, beyaz kutu, BDD, API, statik | Kritik |
| H-06 | Bakiyenin tamamı çekilemiyor. | R-3.4 | BVA, BDD, API, statik | Orta |
| H-07 | PREMIUM hesap günlük limitin tamamını (20.000 TL) çekemiyor. | R-3.5, Bölüm 3 | BVA, API, statik | Orta |
| H-08 | Bakiyesi olan hesap kapatılabiliyor. | R-7.2 | Durum geçişi, API, BDD, statik | Kritik |
| H-09 | Dondurulmuş hesap tekrar dondurulabiliyor. | R-5.1 | Durum geçişi, API, statik | Yüksek |
| H-10 | Dondurulmuş veya kapalı hedef hesaba transfer yapılabiliyor. | R-4.3 | Karar tablosu, API, BDD, statik | Yüksek |
| H-11 | Bir hesaptan aynı hesaba transfer kabul ediliyor. | R-4.4 | Karar tablosu, API, BDD, statik | Yüksek |
| H-12 | Hesap numarasının benzersizliği kontrol edilmiyor. | R-1.5 | Beyaz kutu, statik | Yüksek |
| H-13 | Günlük çekim limiti her gün sıfırlanmıyor; önceki günlerin çekimleri de sayılıyor. | Bölüm 3, G-6 | Beyaz kutu, statik | Yüksek |
| H-14 | Olmayan hesap sorgulanınca 404 yerine 200 ve boş gövde dönüyor. | R-10.2 | API (MockMvc, Postman), statik | Orta |
| H-15 | Eşzamanlı işlemlerde bakiye kayboluyor ya da yoktan para oluşuyor (kayıp güncelleme). | R-2.5, R-4.6, G-5 | Performans (canlı servis), statik | Kritik |

### H-01: Sıfır TL para yatırma kabul ediliyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-2.2 |
| Yeniden üretme adımları | ACTIVE bir hesap aç (1.000 TL) → `POST /deposit {"amount":0}` |
| Beklenen | İşlem reddedilir (400); bakiye ve kayıtlar değişmez. |
| Gerçekleşen | 200 OK; işlem başarılı sayılıyor. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli`<br>`AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri`<br>`AccountControllerIntegrationTest.deposit_sifirTutar_400Donmeli`<br>Postman P-37 |
| Hangi teknikle bulundu | EP, BVA, API, statik |
| Etki seviyesi | Orta |

### H-02: Negatif başlangıç bakiyesiyle hesap açılabiliyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-1.4 |
| Yeniden üretme adımları | `POST /api/accounts` gövdesinde `initialBalance: -100` |
| Beklenen | Reddedilir (400). |
| Gerçekleşen | 201 Created; bakiyesi -100 olan hesap açılıyor. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.createAccount_negatifBakiye_reddedilmeli`<br>`AccountControllerIntegrationTest.createAccount_negatifBakiye_400Donmeli`<br>hesap_acma.feature: Eksi bakiyeyle hesap açılamaz<br>Postman P-38 |
| Hangi teknikle bulundu | EP, API, BDD, statik |
| Etki seviyesi | Yüksek |

### H-03: Dondurulmuş ve kapalı hesaptan para çekilebiliyor; kapalı hesapta yanlış hata türü dönüyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-3.3, Bölüm 7 |
| Yeniden üretme adımları | Hesap aç (1.000 TL) → `POST /freeze` → `POST /withdraw {"amount":100}`. Kapalı hesap için: 0 TL'lik hesap aç → `POST /close` → 100 TL çek |
| Beklenen | Her iki durumda 409 (hesap durumu hatası); bakiye değişmez. |
| Gerçekleşen | Dondurulmuş hesapta 200 ve bakiye 900 oluyor; kapalı hesapta 422 "Yetersiz bakiye" dönüyor. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli`<br>`AccountServiceBlackBoxTest.withdraw_kapaliHesap_durumHatasiVermeli`<br>`AccountControllerIntegrationTest.withdraw_dondurulmusHesap_409Donmeli`<br>para_cekme.feature: Dondurulmuş hesaptan para çekilemez<br>Postman P-39 |
| Hangi teknikle bulundu | EP, API, BDD, statik |
| Etki seviyesi | Yüksek |

### H-04: Reddedilen para yatırma ve çekme denemeleri FAILED olarak kaydedilmiyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-2.7, R-3.8, Bölüm 6 |
| Yeniden üretme adımları | Hesap aç (1.000 TL) → -50 TL yatırmayı dene → `GET /transactions`. Çekim için 1.500 TL çekmeyi dene |
| Beklenen | Her ret için bir FAILED kaydı oluşur. |
| Gerçekleşen | Hiç kayıt oluşmuyor (0). |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.deposit_reddedilince_failedKaydiOlusmali`<br>`AccountServiceBlackBoxTest.withdraw_reddedilince_failedKaydiOlusmali`<br>Postman P-40 |
| Hangi teknikle bulundu | EP, API, statik |
| Etki seviyesi | Düşük |

### H-05: Aylık faizin kuruşları kayboluyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-8.3 |
| Yeniden üretme adımları | STANDARD hesap aç (1.000 TL) → `POST /interest` |
| Beklenen | Faiz 2,50 TL, yeni bakiye 1.002,50 (PREMIUM 2.500,50 için 2.510,92). |
| Gerçekleşen | Faiz 2,00 TL, bakiye 1.002,00 (PREMIUM 2.510,50; 399 TL'de faiz hiç yok). Neden: `longValue()` ve tamsayı bölmesi. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.interest_standartKurusluSonuc_dogruHesaplanmali`<br>`AccountServiceBlackBoxTest.interest_premiumKurusluSonuc_dogruHesaplanmali`<br>`AccountServiceWhiteBoxTest.calculateInterest_tamsayiBolmesi_faiziSifirlamamali`<br>faiz.feature: Faizin kuruşları kaybolmamalı<br>Postman P-41 |
| Hangi teknikle bulundu | EP, beyaz kutu, BDD, API, statik |
| Etki seviyesi | Kritik |

### H-06: Bakiyenin tamamı çekilemiyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-3.4 |
| Yeniden üretme adımları | Hesap aç (100 TL) → `POST /withdraw {"amount":100}` |
| Beklenen | Kabul edilir, bakiye 0 olur. |
| Gerçekleşen | 422 "Yetersiz bakiye". Neden: karşılaştırma `>` yerine `>=`. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli`<br>para_cekme.feature: Bakiyenin tamamı çekilebilmeli<br>Postman P-42 |
| Hangi teknikle bulundu | BVA, BDD, API, statik |
| Etki seviyesi | Orta |

### H-07: PREMIUM hesap günlük limitin tamamını (20.000 TL) çekemiyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-3.5, Bölüm 3 |
| Yeniden üretme adımları | PREMIUM hesap aç (30.000 TL) → `POST /withdraw {"amount":20000}` |
| Beklenen | Kabul edilir (toplam tam 20.000 çekilebilir). |
| Gerçekleşen | 422 "Günlük çekim limiti aşıldı". Neden: `>=` karşılaştırması. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimit_tam20000TL`<br>Postman P-43 |
| Hangi teknikle bulundu | BVA, API, statik |
| Etki seviyesi | Orta |

### H-08: Bakiyesi olan hesap kapatılabiliyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-7.2 |
| Yeniden üretme adımları | Hesap aç (1.000 TL) → `POST /close` (aynısı FROZEN hesapta da oluyor) |
| Beklenen | 409; hesap ACTIVE/FROZEN kalır. |
| Gerçekleşen | 200; hesap CLOSED oluyor ve içindeki 1.000 TL'ye erişilemiyor. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.hesap_aktifBakiyeliHesapKapatilamaz`<br>`AccountServiceBlackBoxTest.hesap_dondurulmusBakiyeliHesapKapatilamaz`<br>`AccountControllerIntegrationTest.close_bakiyeliHesap_409Donmeli`<br>hesap_durumu.feature: Parası olan hesap kapatılamaz<br>Postman P-44 |
| Hangi teknikle bulundu | Durum geçişi, API, BDD, statik |
| Etki seviyesi | Kritik |

### H-09: Dondurulmuş hesap tekrar dondurulabiliyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-5.1 |
| Yeniden üretme adımları | Hesap aç → `POST /freeze` → tekrar `POST /freeze` |
| Beklenen | İkinci istek 409 ile reddedilir. |
| Gerçekleşen | 200 OK dönüyor. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.hesap_dondurulmusHesapTekrarDondurulamaz`<br>`AccountControllerIntegrationTest.freeze_zatenDondurulmus_409Donmeli`<br>Postman P-45 |
| Hangi teknikle bulundu | Durum geçişi, API, statik |
| Etki seviyesi | Yüksek |

### H-10: Dondurulmuş veya kapalı hedef hesaba transfer yapılabiliyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-4.3 |
| Yeniden üretme adımları | Kaynak (1.000 TL) ve hedef (500 TL) hesap aç → hedefi dondur → `POST /api/transactions/transfer` 200 TL |
| Beklenen | 409; iki bakiye de değişmez. |
| Gerçekleşen | 200; para dondurulmuş hesaba geçiyor. Neden: `validateTransferParties` hedefi hiç kontrol etmiyor. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli`<br>`AccountServiceBlackBoxTest.transfer_hedefKapali_reddedilmeli`<br>`AccountControllerIntegrationTest.transfer_hedefDondurulmus_409Donmeli`<br>transfer.feature: Dondurulmuş hesaba para gönderilemez<br>Postman P-46 |
| Hangi teknikle bulundu | Karar tablosu, API, BDD, statik |
| Etki seviyesi | Yüksek |

### H-11: Bir hesaptan aynı hesaba transfer kabul ediliyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-4.4 |
| Yeniden üretme adımları | Hesap aç → `fromAccount` ve `toAccount` aynı olacak şekilde transfer |
| Beklenen | 400 ile reddedilir. |
| Gerçekleşen | 200; işlem geçmişine iki TRANSFER kaydı ekleniyor. |
| Yakalayan test(ler) | `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`<br>`AccountControllerIntegrationTest.transfer_ayniHesap_400Donmeli`<br>transfer.feature: Müşteri aynı hesaba transfer yapamaz<br>Postman P-47 |
| Hangi teknikle bulundu | Karar tablosu, API, BDD, statik |
| Etki seviyesi | Yüksek |

### H-12: Hesap numarasının benzersizliği kontrol edilmiyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-1.5 |
| Yeniden üretme adımları | Rastgele sayı üreteci aynı değeri iki kez verecek şekilde ayarlanır (test içinde) → iki hesap açılır |
| Beklenen | İkinci hesaba farklı bir numara verilir. |
| Gerçekleşen | İki hesap da 1000000042 numarasını alıyor. |
| Yakalayan test(ler) | `AccountServiceWhiteBoxTest.createAccount_numaraCakisirsa_yeniNumaraUretmeli` |
| Hangi teknikle bulundu | Beyaz kutu, statik |
| Etki seviyesi | Yüksek |

### H-13: Günlük çekim limiti her gün sıfırlanmıyor; önceki günlerin çekimleri de sayılıyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | Bölüm 3, G-6 |
| Yeniden üretme adımları | STANDARD hesap aç (10.000 TL) → dünün tarihiyle 5.000 TL'lik başarılı çekim kaydı ekle → bugün 1.000 TL çek |
| Beklenen | Kabul edilir (bugünkü toplam 1.000). |
| Gerçekleşen | 422 "Günlük çekim limiti aşıldı". Neden: `getDailyWithdrawalTotal` tarihe göre süzmüyor. |
| Yakalayan test(ler) | `AccountServiceWhiteBoxTest.withdraw_dunkuCekim_bugunkuLimiteSayilmamali` |
| Hangi teknikle bulundu | Beyaz kutu, statik |
| Etki seviyesi | Yüksek |

### H-14: Olmayan hesap sorgulanınca 404 yerine 200 ve boş gövde dönüyor.

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-10.2 |
| Yeniden üretme adımları | `GET /api/accounts/0000000000` |
| Beklenen | 404 Not Found, Bölüm 7 formatında hata gövdesi. |
| Gerçekleşen | 200 OK, boş gövde. |
| Yakalayan test(ler) | `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli`<br>Postman P-48 |
| Hangi teknikle bulundu | API (MockMvc, Postman), statik |
| Etki seviyesi | Orta |

### H-15: Eşzamanlı işlemlerde bakiye kayboluyor ya da yoktan para oluşuyor (kayıp güncelleme).

| Alan | Ayrıntı |
|---|---|
| İhlal edilen gereksinim | R-2.5, R-4.6, G-5 |
| Yeniden üretme adımları | Canlı serviste 50 kullanıcı 60 sn aynı hesaba 1'er TL yatırır; 20 kullanıcı 30 sn iki hesap arasında karşılıklı 1'er TL transfer yapar; sonunda bakiyeler kayıtlarla karşılaştırılır (JMeter planı) |
| Beklenen | Bakiye = 1.000 + başarılı yatırmaların toplamı (7.451 TL); A + B = 200.000 TL. |
| Gerçekleşen | Bakiye 5.634 TL (1.817 TL kayıp, başarılı yatırmaların yaklaşık %28'i); A + B = 200.004 TL (+4 TL). Aynı yük altında 46 transfer isteği HTTP 500 döndü. |
| Yakalayan test(ler) | performans/bankaccount-yuk-testi.jmx: "91 TUTARLILIK: yatırma", "93 TUTARLILIK: transfer" |
| Hangi teknikle bulundu | Performans (canlı servis), statik |
| Etki seviyesi | Kritik |

---

## 10. Sonuç ve Değerlendirme

### Hangi teknik hangi tür hatayı buldu?

| Teknik | Bulduğu hatalar | Ne tür hatalar |
|---|---|---|
| Denklik sınıfı (EP) | H-01, H-02, H-03, H-04, H-05 | Geçersiz girdinin kabul edilmesi, eksik kayıt, yanlış hesap |
| Sınır değer (BVA) | H-01, H-06, H-07 | `<` ile `<=` karıştırılması (sınırın kendisinde yanlış karar) |
| Karar tablosu | H-10, H-11 | Koşul birleşimlerinden birinin unutulması |
| Durum geçişi | H-08, H-09 | Yasak geçişlere izin verilmesi |
| Beyaz kutu | H-05, H-12, H-13 | Kara kutuyla zor yakalanan iç mantık hataları |
| BDD | H-02, H-03, H-05, H-06, H-08, H-10, H-11 | Diğer tekniklerin bulduğu hataların iş diliyle doğrulanması |
| API (MockMvc, Postman, canlı servis) | H-01–H-11, H-14 | HTTP katmanındaki hatalar ve yanlış durum kodları |
| Performans (JMeter) | H-15 | Eşzamanlılık ve veri tutarlılığı |
| Statik (kod incelemesi) | H-01–H-15 (nedenler) | Hatanın koddaki satırı |

**Yalnızca tek bir teknikle bulunan hatalar:**

- **H-15** yalnızca performans testiyle bulundu; tek istek atan testlerin hepsi yeşildi.
- **H-14** yalnızca API testleriyle bulundu; servis metodu doğru davranıyor, hata controller'da.
- **H-12** ve **H-13** yalnızca beyaz kutu testiyle bulundu. Numara çakışması rastgele olduğu için dışarıdan güvenilir biçimde üretilemiyor; tarihe bağlı hata ise bir gün beklemeden ancak veritabanına eski tarihli kayıt ekleyerek görülebildi.

### Beni en çok şaşırtan hata: H-15

Bu projede beni en çok H-15 şaşırttı. Kara kutu, beyaz kutu, entegrasyon ve Postman testlerinin hepsi aynı varsayıma dayanıyordu: tek bir istek göndermek ve yanıtı beklenenle karşılaştırmak. `service` paketinde %100 dal kapsamına ulaşmama ve hata yakalayan 36 testin hepsini yazmama rağmen, bakiye tutarlılığını bozan bu hata hiçbirinde görünmedi. Çünkü hatanın ortaya çıkması için işlemlerin zaman içinde üst üste binmesi gerekiyor ve dal kapsamı bu boyutu ölçmüyor. JMeter'da aynı hesaba 50 kullanıcı eşzamanlı olarak 1'er TL yatırdığında bakiye 7.451 TL olması gerekirken 5.634 TL oldu: başarılı dönen yatırmaların yaklaşık %28'i (1.817 TL) bakiyeye yansımadı. Karşılıklı transferlerde de toplam para 200.000 TL yerine 200.004 TL çıktı. Bunun nedeni bir yarış durumu (race condition) ve onun sonucu olan kayıp güncelleme: iki işlem aynı bakiye değerini okuyor, ardından birbirinin sonucunun üzerine yazıyor; oku, değiştir, yaz adımı atomik değil. Olası çözümler arasında kritik bölümü kilitlemek, iyimser kilitleme (sürüm alanı) ya da güncellemeyi veritabanında tek bir atomik ifadeyle yapmak sayılabilir. Bu ödevde kasıtlı hataların düzeltilmeden bırakılması istendiği için kodu değiştirmedim, hatayı bulup raporladım. Bundan çıkardığım ders şu: yeşil bir test yalnızca denediği koşulun doğru olduğunu gösterir; kapsama yüzdesi ise testlerin neyi denediğini değil, hangi satırlardan geçildiğini ölçer.

### Baştan başlasam neyi farklı yapardım?

1. **Yük testini projenin sonuna bırakmazdım.** Testleri alt katmanlardan (birim, entegrasyon) başlayarak yazdım ve performans testini en sona bıraktım. En ciddi (Kritik) hata ise yalnızca yük testinde ortaya çıktı. Gereksinimlerdeki tutarlılık maddesi (G-5) eşzamanlılık gerektirdiği için bunu baştan "yalnızca yük altında doğrulanabilir" diye işaretler ve yük testini daha erken planlardım. Böylece bu hatayı proje sonunda değil, düzeltmeye ve incelemeye vakit varken görürdüm.
2. **CI'ı ve hata mesajlarını baştan kurardım.** Selenium testleri yerelde geçiyordu, ancak GitHub Actions'ta çalışmaların bir kısmı kırmızı çıktı (ilk iki düzeltme denemesi sırasındaki 10 çalışmanın 3'ü). Aralıklı (flaky) başarısızlık zamanlamaya bağlı hataların tipik işaretidir ve yerelde yeniden üretmek zordur. İlk varsayımım, tıklamanın sayfa tam yüklenmeden yapıldığıydı; bu tek başına sorunu çözmedi. Sonraki başarısız çalışmanın Cucumber raporuna bakınca Chrome'dan gelen `Node with given id does not belong to the document` hatasını gördüm: eski sayfa öğesinin eskimesini bekleyen kontrol, sayfa değişirken kendisi hata veriyordu. Bunu sayfanın `html` kökünü izleyerek ve düğmeyi her denemede yeniden bularak düzelttim. Çıkış testindeki ilk hatanın kesin nedenini kanıtlayamadım; bu yüzden zaman aşımı mesajına yapılan denemeleri ve sayfanın o anki durumunu ekledim, böylece tekrar olursa neden log'dan okunabilir. Düzeltmeden sonra art arda 12 çalışma yeşil oldu; bu bir kanıt değil, olasılığı azaltan bir gözlemdir. Testleri ilk günden CI'a koysaydım ve hata mesajları baştan sebebi söyleseydi, bunu son haftaya bırakmazdım.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

Repo: https://github.com/iremsubelek/bil002-selenium-22010903038

## K2.1 Seçilen Uygulama

- **Site / uygulama:** The Internet, https://the-internet.herokuapp.com
- **Neden seçildi:** Otomasyon öğrenmek için hazırlanmış, herkese açık bir deneme sitesi; reklam, CAPTCHA ve gerçek ödeme yok.  Yalnızca sitenin kendi sayfasında yazan demo hesap (`tomsmith`) kullanıldı.
- **Test edilen akışlar:** (1) Giriş ve çıkış (`/login`, `/secure`), (2) birkaç saniye sonra yüklenen içerik (`/dynamic_loading/1` ve `/2`), (3) sayfaya öğe ekleme ve silme (`/add_remove_elements/`).

## K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|---|---|---|---|---|
| `giris.feature` | 4 (8 çalıştırma) | 2 pozitif, 2 negatif | Evet (5 Examples satırı) | Doğru giriş; yanlış şifre, yanlış ad, boş ad, boş şifre, ad ile şifrenin yer değiştirmesi; çıkış; giriş yapmadan güvenli sayfaya erişim |
| `dinamik_yukleme.feature` | 2 (3) | 1 pozitif, 1 negatif | Evet (2 satır) | Gizli öğenin ve sonradan oluşturulan öğenin görünmesi; yükleme başlamadan yazının görünmemesi |
| `oge_ekleme.feature` | 2 (3) | 2 pozitif | Evet (2 satır) | İlk açılışta öğe yok; eklenen öğelerden bazılarını silince doğru sayıda öğe kalması |
| **Toplam** | **8 (14)** |  |  |  |

Senaryolar Türkçe Gherkin ile yazıldı (`# language: tr`). Negatif giriş örneklerinden "şifrenin kullanıcı adı kutusuna yazılması" ve "tarayıcının adı otomatik doldurup şifreyi boş bırakması" gerçek kullanımdaki hatalardan esinlenerek seçildi.

## K2.3 Page Object Model Yapısı

Adım tanımları (`stepdefs`) hiçbir yerde `driver.findElement` çağırmaz; yalnızca sayfa sınıflarının metotlarını kullanır.

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|---|---|
| `TemelSayfa` | Ortak taban: adres açma, `WebDriverWait`, sayfa yenilenmesini bekleme, üstteki bilgi mesajını (`#flash`) okuma |
| `LoginPage` | `/login`: kullanıcı adı, şifre, giriş düğmesi; giriş yapma, formun görünürlüğü |
| `SecurePage` | `/secure`: başlık, çıkış düğmesi; çıkış yapma |
| `DynamicLoadingPage` | `/dynamic_loading/{1,2}`: başlat düğmesi, sonuç yazısı |
| `AddRemovePage` | `/add_remove_elements/`: ekle düğmesi, eklenen öğeler; ekleme, silme, sayma |

Destek sınıfları: `Tarayici` (Chrome'u açar/kapatır, `-Dheadless=true` ile pencere açmadan çalışır), `Kancalar` (her senaryoda yeni tarayıcı; başarısız senaryoda ekran görüntüsünü rapora ve `target/ekran-goruntuleri/` altına kaydeder). Adım sınıfları aynı tarayıcıyı PicoContainer ile paylaşır.

## K2.4 Bekleme (Wait) Stratejisi

`Thread.sleep` hiç kullanılmadı. Bütün beklemeler `TemelSayfa` içindeki 15 saniyelik `WebDriverWait` ile yapılır:

| Nerede | ExpectedConditions | Neden |
|---|---|---|
| Her öğe erişimi (`gorunenOge`) | `visibilityOfElementLocated` | Öğe görünür olana kadar bekler |
| Giriş ve çıkış düğmeleri | Sayfa kökünün (`html`) eskimesi (en çok 20 sn) | Tıklamadan önce alınan `html` öğesinin eskimesini bekler; böylece eski sayfadaki mesaj okunmaz. Düğme her denemede yeniden aranır, tıklama sayfayı değiştirmezse JavaScript ile tekrarlanır |
| Dinamik yükleme sonucu | `visibilityOfElementLocated` | Yazı yaklaşık 5 sn sonra çıkıyor; sabit süre beklenmeden, görünür olduğu anda devam edilir |
| Öğe ekleme/silme | `numberOfElementsToBe` | Her tıklamadan sonra öğe sayısının gerçekten değişmesini bekler |

## K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Çözüm |
|---|---|
| Giriş sonrası mesaj, sayfa henüz yenilenmeden eski sayfadan okunabilir (zamanlama) | Tıklamadan önce sayfanın kökü (`html`) alınıyor; tıklamadan sonra bu kökün eskimesi, yani eski sayfanın gitmesi bekleniyor |
| Bilgi mesajının metninde kapatma işareti (×) da geliyor | `bilgiMesaji()` metodu işareti temizleyip karşılaştırıyor |
| Dinamik içerik: 2 numaralı sayfada sonuç öğesi başta hiç yok | Öğe aranmadan önce görünür olması bekleniyor; "görünmemeli" kontrolü `findElements` ile istisnasız yapılıyor |
| GitHub Actions'ta giriş/çıkış testleri aralıklı kırmızı oldu (ilk iki düzeltme denemesi sırasındaki 10 çalışmanın 3'ünde) | İki ayrı sebep bulundu. (1) Çıkış testinde tıklama sayfayı değiştirmedi: 15 sn zaman aşımı, ekran görüntüsünde tarayıcı hâlâ Secure Area sayfasındaydı; bu sebep kesin olarak kanıtlanamadı. (2) Giriş testinde tıklama sayfayı değiştirdi ama "eski öğe eskidi mi" kontrolü Chrome'un `Node with given id does not belong to the document` hatasıyla düştü (test kodunun zamanlama hatası). Çözüm: sayfa değişimi `html` kökünün eskimesiyle izleniyor ve bu hata "sayfa değişti" sayılıyor; düğme her denemede yeniden aranıyor; ilk tıklama işe yaramazsa JavaScript ile tekrarlanıyor; zaman aşımı mesajı denemeleri yazıyor. Düzeltmeden sonra art arda 12 çalışma yeşil (#12–#23: 2 push, 10 elle başlatılan; ekran görüntüsü aşağıda, güncel durum için repodaki Actions sekmesine bakınız) |
| Türkçe Windows'ta büyük/küçük harf dönüşümü (i/İ) sorun çıkarabilir | Surefire `argLine` ile testler İngilizce yerel ayarla ve UTF-8 ile çalıştırılıyor |
| Kırılgan konum belirleyiciler | Mümkün olan yerde `id` ve form içi CSS seçicileri (`form#login input#username`) kullanıldı |
| Chrome sürümü Selenium'un bildiği CDP sürümünden yeni olduğu için uyarı | Testleri etkilemiyor; sürücüyü Selenium Manager otomatik yönetiyor |

## K2.6 Çalıştırma Sonucu

`mvn test` (yerel, Windows 11, Java 21, Chrome, `-Dheadless=true`): `Tests run: 14, Failures: 0, Errors: 0`, BUILD SUCCESS, süre yaklaşık 1 dakika. Aynı testler GitHub Actions'ta her push'ta headless Chrome ile çalışır ve Cucumber HTML raporu çalışma çıktısı (artifact) olarak yüklenir; yerel çalıştırmanın raporu repoda `docs/cucumber-report.html` olarak da durur.

![Cucumber raporu: 14 passed](img/selenium-cucumber-raporu.png)

![Selenium reposu GitHub Actions](img/selenium-actions.png)
