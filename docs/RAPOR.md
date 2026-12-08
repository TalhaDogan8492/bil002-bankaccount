# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Muhammed Talha Doğan
**Öğrenci No:** 24010903090
**Tarih:** 8 Aralık 2026
**Kısım 1 Repo URL (BankAccount):** https://github.com/TalhaDogan8492/bil002-bankaccount
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/TalhaDogan8492/bil002-selenium-cucumber

---

## Özet

Bu çalışmada kasıtlı hatalar içeren BankAccount API'si `src/main` koduna dokunulmadan (yalnızca TDD
özelliği eklendi) test edildi. Doğru davranışın tek referansı `docs/GEREKSINIMLER.md` alındı.

| Ölçü | Değer |
|------|-------|
| JUnit testi | 186 (kara kutu 89, beyaz kutu 46, entegrasyon 46, TDD 5) |
| Cucumber senaryosu (örnek satırları dahil) | 71 (7 feature + şablondaki örnek) |
| Toplam | 257 test: 196 geçiyor, 61 `@hata` testi hatayı yakalıyor (kırmızı) |
| Postman | 41 istek, 8 klasör |
| JMeter | 4 thread grubu; yerelde 16.572, canlı serviste 11.598 istek |
| Service dal kapsamı (JaCoCo) | %100 (52/52) |
| Bulunan hata | **16** (H-01 … H-16): 4 Kritik, 6 Yüksek, 5 Orta, 1 Düşük |

CI'da `mvn test -DexcludedGroups=hata` adımı yeşil; hatayı yakalayan testler `@Tag("hata")` /
`@hata` ile işaretli ve ayrı adımda çalışıp özetleniyor. Kırmızı testlerin **tamamı** `hata`
etiketli, `hata` etiketli testlerin hiçbiri yanlışlıkla geçmiyor (otomatik olarak karşılaştırıldı).

---

## 1. Statik Test Sonuçları

Statik test üç yoldan yapıldı: projenin Checkstyle kuralları (`checkstyle.xml`, CI'da zorunlu), PMD 7
(`bestpractices`, `errorprone`, `design` kural setleri; pom değiştirilmeden komut satırından
`mvn org.apache.maven.plugins:maven-pmd-plugin:3.24.0:pmd`) ve gereksinimlere karşı **manuel kod
incelemesi** (beyaz kutu test tasarımı sırasında). Satır numaraları `src/main/java/tr/edu/sakarya/bil002/`
altındaki dosyalara aittir.

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle 10.17.0 | `src/main` (tümü) | 0 ihlal | — | Kod stil kurallarına uyuyor. Stil kontrolü mantık hatalarını bulmaz. |
| 2 | PMD 7 | `service/AccountService.java:200` | `UnusedFormalParameter`: `validateTransferParties` içinde `target` parametresi kullanılmıyor | Yüksek | Hedef hesabın durumu hiç kontrol edilmiyor → **H-05**. Statik analizin doğrudan bulduğu tek mantık hatası. |
| 3 | Kod incelemesi | `service/AccountService.java:80` | `amount < 0` koşulu 0'ı geçirir; `NaN` de tüm karşılaştırmalarda `false` döner | Orta | **H-01**, **H-13** (`amount <= 0` ve `Double.isFinite` olmalı). |
| 4 | Kod incelemesi | `service/AccountService.java:53` | Negatif `initialBalance` için kontrol yok | Yüksek | **H-08** |
| 5 | Kod incelemesi | `service/AccountService.java:93-106` | `withdraw` içinde `requireActive` çağrılmıyor (`deposit`'te :83'te var) | Yüksek | **H-03** |
| 6 | Kod incelemesi | `service/AccountService.java:207` | `amount >= bakiye` → tam bakiye çekilemez | Orta | **H-02** (`>` olmalı) |
| 7 | Kod incelemesi | `service/AccountService.java:223` | PREMIUM dalında `total >= limit`, STANDARD dalında `>`: tutarsız sınır | Orta | **H-11** |
| 8 | Kod incelemesi | `service/AccountService.java:136` | `freezeAccount` yalnızca `CLOSED`'u reddediyor | Orta | **H-07** (`status != ACTIVE` olmalı) |
| 9 | Kod incelemesi | `service/AccountService.java:155-164` | `closeAccount` içinde bakiye = 0 kontrolü yok | Kritik | **H-06** |
| 10 | Kod incelemesi | `service/AccountService.java:172` | `getBalance().longValue() * annualRate / 100 / 12`: `int`/`long` aritmetiği kuruşları atıyor | Kritik | **H-10** |
| 11 | Kod incelemesi | `service/AccountService.java:234`, `model/Account.java:24` | Numara benzersizlik kontrolü yok, sütunda `unique` kısıtı yok | Yüksek | **H-12** |
| 12 | Kod incelemesi | `service/TransactionService.java:59-66` | `getDailyWithdrawalTotal` tarih filtresi uygulamıyor | Yüksek | **H-14** |
| 13 | Kod incelemesi | `service/TransactionService.java:28-34` | `record()` her zaman `SUCCESS` yazıyor; ret yollarında kayıt hiç çağrılmıyor | Düşük | **H-09** |
| 14 | Kod incelemesi | `controller/AccountController.java:51` | `.orElse(ResponseEntity.ok(null))`: bulunamayan hesap için 200 + boş gövde | Orta | **H-15** |
| 15 | Kod incelemesi | `service/AccountService.java:85, 101, 121-126` + `model/Account.java` | Bakiye oku-değiştir-yaz deseni; `@Version` (iyimser kilit) veya `SELECT … FOR UPDATE` yok | Kritik | Eşzamanlı isteklerde kayıp güncelleme şüphesi → JMeter ile kanıtlandı: **H-16** |
| 16 | Kod incelemesi | `model/Account.java:31` | Para `Double` ile tutuluyor (G-1: en küçük birim 1 kuruş) | Düşük | Kayan nokta yuvarlama riski; `BigDecimal` önerilir. Testlerde 0,001 tolerans (G-2) kullanıldığı için ayrı hata olarak sayılmadı. |

---

## 2. Kara Kutu Test Vakaları

Kara kutu testleri `src/test/java/tr/edu/sakarya/bil002/blackbox/` altındadır ve yalnızca
GEREKSINIMLER.md'ye bakılarak tasarlandı (89 test, bunların
21 tanesi `@hata`). Her testin `@DisplayName`'i tablodaki kimlik ile başlar
ve ilgili kural kodunu içerir. **Sonuç** sütununda ✔ kurala uygun davranışı, ✘ hatayı yakalayan
(kırmızı) testi gösterir.

### 2.1 Denklik Sınıfı Tablosu

Denklik sınıfları: tutar (`> 0` geçerli; `0`, negatif, `null`, limit üstü geçersiz), hesap türü
(`STANDARD`, `PREMIUM` geçerli; tanımsız, küçük harf, `null` geçersiz), sahip adı (dolu geçerli; `null`,
`""`, yalnız boşluk geçersiz), hesap durumu (`ACTIVE` geçerli; `FROZEN`, `CLOSED` geçersiz), hesap
varlığı (var / yok).

| Test ID | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------|----------|-------------|-------|
| EP-01 | deposit: geçerli tutar (0 < amount <= limit, ACTIVE) | kabul edilir (R-2.5) | Beklendiği gibi | ✔ |
| EP-02 | deposit: amount = 0 geçersiz sınıf | reddedilir (R-2.2) | Kabul edildi, hata fırlatılmadı | ✘ H-01 |
| EP-03 | deposit: negatif tutar geçersiz sınıf | reddedilir (R-2.2) | Beklendiği gibi | ✔ |
| EP-04 | deposit: FROZEN hesaba yatırma | reddedilir (409) (R-2.3) | Beklendiği gibi | ✔ |
| EP-05 | deposit: CLOSED hesaba yatırma | reddedilir (409) (R-2.3) | Beklendiği gibi | ✔ |
| EP-06 | createAccount: geçerli STANDARD hesap ACTIVE | açılır, bakiye doğru (R-1.6) | Beklendiği gibi | ✔ |
| EP-07 | createAccount: geçerli PREMIUM hesap ACTIVE | açılır (R-1.2, R-1.6) | Beklendiği gibi | ✔ |
| EP-08 | createAccount | hesap numarası 10 hane, yalnız rakam, ilk hane 0 değil, benzersiz (§2.1, R-1.5) | Beklendiği gibi | ✔ |
| EP-09 | createAccount: ownerName null | reddedilir (400) (R-1.1) | Beklendiği gibi | ✔ |
| EP-10 | createAccount: ownerName boş "" | reddedilir (400) (R-1.1) | Beklendiği gibi | ✔ |
| EP-11 | createAccount: ownerName yalnız boşluk | reddedilir (400) (R-1.1) | Beklendiği gibi | ✔ |
| EP-12 | createAccount: tanımsız hesap türü (GOLD) | reddedilir (400) (R-1.2) | Beklendiği gibi | ✔ |
| EP-13 | createAccount: küçük harf "standard" | reddedilir (birebir eşleşme) (R-1.2) | Beklendiği gibi | ✔ |
| EP-14 | createAccount: hesap türü null | reddedilir (400) (R-1.2) | Beklendiği gibi | ✔ |
| EP-15 | createAccount: initialBalance null | bakiye 0.0 (R-1.3) | Beklendiği gibi | ✔ |
| EP-16 | createAccount: negatif initialBalance | reddedilir (400) (R-1.4) | Hesap negatif bakiyeyle açıldı | ✘ H-08 |
| EP-17 | createAccount: hesap açılışı için işlem kaydı | oluşturulmaz (R-1.7, §6) | Beklendiği gibi | ✔ |
| EP-18 | deposit | başarılı yatırmada DEPOSIT/SUCCESS kaydı, balanceAfter = yeni bakiye (R-2.6) | Beklendiği gibi | ✔ |
| EP-19 | deposit | reddedilen denemede DEPOSIT/FAILED kaydı, balanceAfter değişmemiş (R-2.7, §6) | FAILED kaydı oluşmadı | ✘ H-09 |
| EP-20 | deposit: olmayan hesap | hesap bulunamadı (404), kayıt oluşmaz (R-2.1) | Beklendiği gibi | ✔ |
| EP-21 | withdraw: geçerli çekim bakiyeden | düşülür, WITHDRAWAL/SUCCESS kaydı (R-3.6, R-3.7) | Beklendiği gibi | ✔ |
| EP-22 | withdraw: amount = 0 | reddedilir (400) (R-3.2) | Beklendiği gibi | ✔ |
| EP-23 | withdraw: negatif tutar | reddedilir (400), bakiye artmaz (R-3.2, G-4) | Beklendiği gibi | ✔ |
| EP-24 | withdraw: FROZEN hesaptan çekim | reddedilir (409) (R-3.3) | Çekim yapıldı, bakiye düştü | ✘ H-03 |
| EP-25 | withdraw: CLOSED hesaptan çekim | reddedilir (R-3.3) | Beklendiği gibi | ✔ |
| EP-26 | withdraw: olmayan hesap | hesap bulunamadı (404) (R-3.1) | Beklendiği gibi | ✔ |
| EP-27 | withdraw | reddedilen denemede WITHDRAWAL/FAILED kaydı, balanceAfter değişmemiş (R-3.8) | FAILED kaydı oluşmadı | ✘ H-09 |
| EP-28 | interest: STANDARD 1.000,00 | faiz 2,50, yeni bakiye 1.002,50 (R-8.2, R-8.4) | Yeni bakiye 1002.0 (kuruşlar atıldı) | ✘ H-10 |
| EP-29 | interest: PREMIUM 1.000,00 | faiz 4,17 (yuvarlama), yeni bakiye 1.004,17 (R-8.3) | Yeni bakiye 1004.0 (kuruşlar atıldı) | ✘ H-10 |
| EP-30 | interest: STANDARD 12.000,00 | yeni bakiye 12.030,00 (§5.8 örnek) | Beklendiği gibi | ✔ |
| EP-31 | interest: PREMIUM 2.500,50 | faiz 10,42, yeni bakiye 2.510,92 (§5.8 örnek) | Yeni bakiye 2510.5 (kuruşlar atıldı) | ✘ H-10 |
| EP-32 | interest: STANDARD 0,00 | faiz 0,00, bakiye 0,00 (§5.8 örnek) | Beklendiği gibi | ✔ |
| EP-33 | interest | INTEREST/SUCCESS kaydı, amount = faiz tutarı (R-8.5) | Faiz kaydı 2.0 (kuruşlar atıldı) | ✘ H-10 |
| EP-34 | interest: FROZEN hesaba faiz | uygulanmaz (409) (R-8.1) | Beklendiği gibi | ✔ |
| EP-35 | interest: CLOSED hesaba faiz | uygulanmaz (409) (R-8.1) | Beklendiği gibi | ✔ |
| EP-36 | history: en yeni işlem | ilk sırada (azalan) (R-9.3) | Beklendiği gibi | ✔ |
| EP-37 | history: SUCCESS ve FAILED işlemlerin hepsi | döner (R-9.2) | FAILED kaydı oluşmadı | ✘ H-09 |
| EP-38 | history: CLOSED hesabın geçmişi | sorgulanabilir (R-9.4, §4.3) | Beklendiği gibi | ✔ |
| EP-39 | history: olmayan hesap | hesap bulunamadı (404) (R-9.1) | Beklendiği gibi | ✔ |
| EP-40 | getAccount: olmayan hesap | hesap bulunamadı (404) (R-10.2) | Beklendiği gibi | ✔ |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | deposit `amount` | > 0 | 0,00 | reddedilir (R-2.2) | Kabul edildi, hata fırlatılmadı | ✘ H-01 |
| BVA-02 | deposit `amount` | > 0 | 0,01 | kabul edilir (G-1, R-2.2) | Beklendiği gibi | ✔ |
| BVA-03 | deposit `amount` (STANDARD) | ≤ 10.000 | 10.000,00 | kabul edilir (R-2.4, §3) | Beklendiği gibi | ✔ |
| BVA-04 | deposit `amount` (STANDARD) | ≤ 10.000 | 10.000,01 | reddedilir (422) (R-2.4, §3) | Beklendiği gibi | ✔ |
| BVA-05 | withdraw `amount` | ≤ bakiye | = bakiye | çekilebilir, bakiye 0 olur (R-3.4) | 422 "Yetersiz bakiye" ile reddedildi | ✘ H-02 |
| BVA-06 | withdraw `amount` | ≤ bakiye | bakiye + 0,01 | reddedilir (422) (R-3.4) | Beklendiği gibi | ✔ |
| BVA-07 | deposit `amount` (PREMIUM) | ≤ 50.000 | 50.000,00 | kabul edilir (R-2.4) | Beklendiği gibi | ✔ |
| BVA-08 | deposit `amount` (PREMIUM) | ≤ 50.000 | 50.000,01 | reddedilir (422) (R-2.4) | Beklendiği gibi | ✔ |
| BVA-09 | deposit `amount` (STANDARD) | ≤ 10.000 | 9.999,99 | kabul edilir (R-2.4) | Beklendiği gibi | ✔ |
| BVA-10 | günlük çekim toplamı (STANDARD) | ≤ 5.000 | 5.000,00 | çekilebilir (§3) | Beklendiği gibi | ✔ |
| BVA-11 | günlük çekim toplamı (STANDARD) | ≤ 5.000 | 5.000,01 | reddedilir (422) (R-3.5) | Beklendiği gibi | ✔ |
| BVA-12 | günlük çekim toplamı (STANDARD) | ≤ 5.000 | 3.000 + 2.000 | kabul edilir (§3) | Beklendiği gibi | ✔ |
| BVA-13 | günlük çekim toplamı (STANDARD) | ≤ 5.000 | 5.000 + 0,01 | reddedilir (422) (R-3.5) | Beklendiği gibi | ✔ |
| BVA-14 | günlük çekim toplamı (PREMIUM) | ≤ 20.000 | 20.000,00 | çekilebilir (§3) | 422 "Günlük çekim limiti aşıldı" ile reddedildi | ✘ H-11 |
| BVA-15 | günlük çekim toplamı (PREMIUM) | ≤ 20.000 | 20.000,01 | reddedilir (422) (R-3.5) | Beklendiği gibi | ✔ |
| BVA-16 | günlük çekim toplamı (FAILED deneme sonrası) | ≤ 5.000 | 6.000 (red) + 5.000 | sayılmaz (§3, §6) | Beklendiği gibi | ✔ |
| BVA-17 | günlük çekim toplamı (transfer sonrası) | ≤ 5.000 | 6.000 transfer + 5.000 çekim | dahil edilmez (R-4.8) | Beklendiği gibi | ✔ |
| BVA-18 | withdraw `amount`, bakiye 0,01 | ≤ bakiye | 0,01 | çekilebilir (en küçük birim) (G-1, R-3.4) | 422 "Yetersiz bakiye" ile reddedildi | ✘ H-02 |
| ST-04b | close: bakiye | = 0 | 0,01 | reddedilir (R-7.2) | Hesap kapatıldı (CLOSED), bakiye hesapta kaldı | ✘ H-06 |

### 2.3 Karar Tablosu

Transfer (`POST /api/transactions/transfer`) kuralları R-4.1 … R-4.8 ve G-4/G-5'ten çıkarıldı.
E = evet, H = hayır, – = önemsiz (önceki bir koşul zaten sonucu belirliyor). Her ret kuralında ayrıca
**iki bakiyenin de değişmediği** (G-4, G-5), başarılı kuralda her iki hesapta `TRANSFER/SUCCESS` kaydı
(R-4.7) ve toplam paranın korunduğu (KT-16) doğrulanır.

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 | K10 |
|---------------|----|----|----|----|----|----|----|----|----|----|
| **Koşul:** | | | | | | | | | | |
| Tutar > 0 (R-4.1) | E | H | E | E | E | E | E | E | E | E |
| Kaynak hesap var (R-4.2) | E | – | H | E | E | E | E | E | E | E |
| Hedef hesap var (R-4.2) | E | – | – | H | E | E | E | E | E | E |
| Kaynak durumu (R-4.3) | ACTIVE | – | – | – | FROZEN | CLOSED | ACTIVE | ACTIVE | ACTIVE | ACTIVE |
| Hedef durumu (R-4.3) | ACTIVE | – | – | – | – | – | FROZEN | CLOSED | ACTIVE | ACTIVE |
| Kaynak ≠ hedef (R-4.4) | E | – | – | – | – | – | E | E | H | E |
| Bakiye ≥ tutar (R-4.5) | E | – | – | – | – | – | – | – | – | H |
| **Eylem:** | | | | | | | | | | |
| İşlem | Transfer yapılır | Ret | Ret | Ret | Ret | Ret | Ret | Ret | Ret | Ret |
| Beklenen HTTP kodu | 200 | 400 | 404 | 404 | 409 | 409 | 409 | 409 | 400 | 422 |
| Test ID | KT-01, KT-07, KT-13, KT-14, KT-15, KT-16 | KT-10, KT-11 | KT-09 | KT-08 | KT-02 | KT-12 | KT-03 | KT-04 | KT-05 | KT-06 |
| Sonuç | ✔ ✔ ✔ ✔ ✔ ✔ | ✔ ✔ | ✔ | ✔ | ✔ | ✔ | ✘ H-05 | ✘ H-05 | ✘ H-04 | ✔ |

K1 kuralı ayrıca BVA ile genişletildi: KT-07 bakiyenin **tamamının** transferi (R-4.5), KT-15
günlük çekim limitinden büyük transfer (R-4.8). K7–K9 kuralları uygulamanın atladığı kontrollerdir
(H-05, H-04).

### 2.4 Durum Geçiş Tablosu

GEREKSINIMLER §4'teki durum makinesi (`(H-xx)` etiketli oklar, kurala göre yasak olduğu hâlde uygulamanın izin verdiği geçişlerdir):

```mermaid
stateDiagram-v2
    [*] --> ACTIVE: createAccount
    ACTIVE --> FROZEN: freeze
    FROZEN --> ACTIVE: unfreeze
    ACTIVE --> CLOSED: close [bakiye = 0]
    FROZEN --> CLOSED: close [bakiye = 0]
    ACTIVE --> CLOSED: close [bakiye ≠ 0] (H-06)
    FROZEN --> CLOSED: close [bakiye ≠ 0] (H-06)
    FROZEN --> FROZEN: freeze (H-07)
    CLOSED --> [*]
```

Geçerli 5 geçiş ve geçersiz tüm (durum × olay) çiftleri test edildi (tam geçiş kapsamı, 0-switch).
ST-12 çok adımlı bir yolu (1-switch), ST-13 geçişlerin işlem kaydı oluşturmadığını doğrular.

| Test ID | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|------------------|------|----------------|-------------------|-------|
| ST-01 | ACTIVE | freeze | FROZEN | FROZEN | ✔ |
| ST-02 | ACTIVE | unfreeze | ACTIVE (409) | ACTIVE (409) | ✔ |
| ST-03 | ACTIVE | close [bakiye = 0] | CLOSED | CLOSED | ✔ |
| ST-04 | ACTIVE | close [bakiye ≠ 0] | ACTIVE (409) | CLOSED (200) | ✘ H-06 |
| ST-04b | ACTIVE | close [bakiye = 0,01] | ACTIVE (409) | CLOSED (200) | ✘ H-06 |
| ST-05 | FROZEN | freeze | FROZEN (409) | FROZEN (200, ret yok) | ✘ H-07 |
| ST-06 | FROZEN | unfreeze | ACTIVE | ACTIVE | ✔ |
| ST-07 | FROZEN | close [bakiye = 0] | CLOSED | CLOSED | ✔ |
| ST-08 | FROZEN | close [bakiye ≠ 0] | FROZEN (409) | CLOSED (200) | ✘ H-06 |
| ST-09 | CLOSED | freeze | CLOSED (409) | CLOSED (409) | ✔ |
| ST-10 | CLOSED | unfreeze | CLOSED (409) | CLOSED (409) | ✔ |
| ST-11 | CLOSED | close | CLOSED (409) | CLOSED (409) | ✔ |
| ST-12 | ACTIVE | freeze → unfreeze → freeze → close | CLOSED (yol testi) | CLOSED (yol testi) | ✔ |
| ST-13 | ACTIVE | freeze / unfreeze / close | İşlem kaydı oluşmaz (§6) | İşlem kaydı oluşmaz (§6) | ✔ |
| ST-14 | (hesap yok) | freeze / unfreeze / close | 404 | 404 | ✔ |

---

## 3. Beyaz Kutu Test Sonuçları

Beyaz kutu testleri (`whitebox/`, 46 test, 14 `@hata`) `AccountService` ve
`TransactionService`'in her `if` koşulunun hem doğru hem yanlış dalını hedefler. Doğal yoldan
ulaşılamayan dallar için Spring bean'inin `Random` alanı `ReflectionTestUtils` ile sabitlendi (H-12),
işlem kaydının zamanı repository üzerinden düne çekildi (H-14) ve `FAILED` kayıtlar doğrudan
eklendi (H-09 yüzünden uygulama hiç `FAILED` yazmıyor).

JaCoCo sonuçları (`docs/kapsama/jacoco.csv`, `mvn test jacoco:report`):

- **Branch Coverage (service paketi): %100** (52/52 dal) — tüm proje: %94.6 (53/56)
- **Statement (satır) Coverage (service paketi): %100** (133/133 satır), komut (instruction) %100 — tüm proje satır: %83.1

![JaCoCo genel](img/jacoco-genel.png)
![JaCoCo service paketi](img/jacoco-service.png)

**Önemli gözlem:** Service paketinde dal kapsamı %100 olmasına rağmen beyaz kutu testleri 13 farklı
hatayı yakaladı. Bunların çoğu **olmayan bir dal**dır (eksik kontrol): kapsam aracı yazılmamış kodu
ölçemez. Bu yüzden tabloda "dal yok" satırları, gereksinimde olup kodda karşılığı bulunmayan
koşullardır; test bu durumda kuralın beklediği davranışı doğrular ve kırmızı kalır.

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `createAccount` | WB-01: ownerName == null → true dalı (kısa devre) | `AccountServiceWhiteBoxTest.createAccount_adNull` | Evet |
| `createAccount` | WB-02: ownerName.isBlank() == true dalı | `AccountServiceWhiteBoxTest.createAccount_adBosluk` | Evet |
| `createAccount` | WB-03: tür ne STANDARD ne PREMIUM → iki koşul da true, reddedilir | `AccountServiceWhiteBoxTest.createAccount_turGecersiz` | Evet |
| `createAccount` | WB-04: tür STANDARD → ilk koşul false (kısa devre), ad kırpılarak kaydedilir | `AccountServiceWhiteBoxTest.createAccount_standartVeAdKirpilir` | Evet |
| `createAccount` | WB-05: tür PREMIUM → ilk koşul true, ikinci false | `AccountServiceWhiteBoxTest.createAccount_premium` | Evet |
| `createAccount` | WB-06: initialBalance != null dalı → verilen bakiye | `AccountServiceWhiteBoxTest.createAccount_baslangicVerilmis` | Evet |
| `createAccount` | WB-07: initialBalance == null dalı → 0.0 | `AccountServiceWhiteBoxTest.createAccount_baslangicNull` | Evet |
| `createAccount` | WB-08: negatif initialBalance için kontrol dalı yok → reddedilmeli | `AccountServiceWhiteBoxTest.createAccount_negatifBaslangicDaliYok` | Dal kodda yok → H-08 |
| `generateAccountNumber` | WB-09: rastgele üretici aynı değeri verse de numaralar benzersiz olmalı | `AccountServiceWhiteBoxTest.createAccount_cakisanNumaraUretilmemeli` | Evet, hatalı davranış → H-12 |
| `getAccount` | WB-10: orElseThrow → hesap yok dalı | `AccountServiceWhiteBoxTest.getAccount_yok` | Evet |
| `findAccount / getAllAccounts` | WB-11: var olan hesap döner, olmayan için boş Optional | `AccountServiceWhiteBoxTest.findAccount_ve_getAllAccounts` | Evet |
| `deposit` | WB-12: amount == null → true dalı (kısa devre) | `AccountServiceWhiteBoxTest.deposit_tutarNull` | Evet |
| `deposit` | WB-13: amount < 0 → true dalı | `AccountServiceWhiteBoxTest.deposit_tutarNegatif` | Evet |
| `deposit` | WB-14: amount == 0 → 'amount < 0' false olduğu için geçiyor, reddedilmeli | `AccountServiceWhiteBoxTest.deposit_tutarSifir` | Evet, hatalı davranış → H-01 |
| `deposit` | WB-15: amount = NaN → koşulların hepsi false, bakiye NaN olur; reddedilmeli | `AccountServiceWhiteBoxTest.deposit_tutarNaN` | Evet, hatalı davranış → H-13 |
| `deposit` | WB-16: requireActive → status != ACTIVE true dalı | `AccountServiceWhiteBoxTest.deposit_aktifDegil` | Evet |
| `deposit` | WB-17: checkDepositLimit PREMIUM dalı, amount > 50000 true/false | `AccountServiceWhiteBoxTest.deposit_premiumLimitDali` | Evet |
| `deposit` | WB-18: checkDepositLimit STANDARD dalı, amount > 10000 true/false | `AccountServiceWhiteBoxTest.deposit_standartLimitDali` | Evet |
| `withdraw` | WB-19: amount == null / amount <= 0 dalları | `AccountServiceWhiteBoxTest.withdraw_tutarGecersiz` | Evet |
| `withdraw` | WB-20: ensureSufficientBalance amount >= bakiye true dalı (bakiyeden fazla) | `AccountServiceWhiteBoxTest.withdraw_yetersizBakiye` | Evet |
| `withdraw` | WB-21: amount == bakiye → '>=' yüzünden reddediliyor; kabul edilmeli | `AccountServiceWhiteBoxTest.withdraw_tamBakiyeSiniri` | Evet, hatalı davranış → H-02 |
| `checkDailyWithdrawalLimit` | WB-22: PREMIUM dalı, total == 20000 kabul edilmeli | `AccountServiceWhiteBoxTest.withdraw_gunlukLimitKontrol_premium` | Evet, hatalı davranış → H-11 |
| `withdraw` | WB-23: PREMIUM dalı, total >= 20000 false (19.999,99 kabul) | `AccountServiceWhiteBoxTest.withdraw_premiumLimitAlti` | Evet |
| `checkDailyWithdrawalLimit` | WB-24/25: STANDARD dalı, total > 5000 false/true | `AccountServiceWhiteBoxTest.withdraw_gunlukLimitKontrol_standart` | Evet |
| `withdraw` | WB-26: hesap durumu için dal yok → FROZEN hesaptan çekim reddedilmeli | `AccountServiceWhiteBoxTest.withdraw_durumKontroluYok` | Dal kodda yok → H-03 |
| `withdraw` | WB-27: bakiyesi kalmış CLOSED hesaptan çekim reddedilmeli | `AccountServiceWhiteBoxTest.withdraw_kapaliHesaptanCekim` | Evet, hatalı davranış → H-03, H-06 |
| `getDailyWithdrawalTotal` | WB-28: dünkü çekim bugünün limitine sayılmamalı | `AccountServiceWhiteBoxTest.withdraw_dunkuCekimBugunuEtkilememeli` | Evet, hatalı davranış → H-14 |
| `getDailyWithdrawalTotal` | WB-29: bugünkü başarılı çekimler toplanır (3000 + 2001 > 5000) | `AccountServiceWhiteBoxTest.withdraw_bugunkuCekimlerToplanir` | Evet |
| `transfer` | WB-30: amount == null / amount <= 0 dalları | `AccountServiceWhiteBoxTest.transfer_tutarGecersiz` | Evet |
| `transfer` | WB-31: kaynak/hedef getAccount → bulunamadı dalları | `AccountServiceWhiteBoxTest.transfer_hesapYok` | Evet |
| `transfer` | WB-32: validateTransferParties source != ACTIVE true dalı | `AccountServiceWhiteBoxTest.transfer_kaynakAktifDegil` | Evet |
| `transfer` | WB-33: validateTransferParties hedef durumu için dal yok → FROZEN hedef reddedilmeli | `AccountServiceWhiteBoxTest.transfer_hedefDurumuKontrolEdilmiyor` | Dal kodda yok → H-05 |
| `transfer` | WB-34: aynı hesap kontrolü için dal yok → reddedilmeli | `AccountServiceWhiteBoxTest.transfer_ayniHesapDaliYok` | Dal kodda yok → H-04 |
| `transfer` | WB-35: bakiye < amount true (red) ve false (başarılı) dalları | `AccountServiceWhiteBoxTest.transfer_bakiyeDallari` | Evet |
| `calculateInterest` | WB-36: PREMIUM.equals(tur) == true dalı → %5 (2.400 → 10,00) | `AccountServiceWhiteBoxTest.calculateInterest_premiumHesap_dogruFaiz` | Evet |
| `calculateInterest` | WB-37: PREMIUM.equals(tur) == false dalı → %3 (12.000 → 30,00) | `AccountServiceWhiteBoxTest.calculateInterest_standartHesap_dogruFaiz` | Evet |
| `freezeAccount` | WB-38: status == CLOSED true (red) / false (FROZEN yapılır) dalları | `AccountServiceWhiteBoxTest.freeze_dallari` | Evet |
| `freezeAccount` | WB-39: FROZEN hesap için dal yok → tekrar dondurma reddedilmeli | `AccountServiceWhiteBoxTest.freeze_zatenDondurulmus` | Dal kodda yok → H-07 |
| `unfreezeAccount` | WB-40: status != FROZEN true (red) / false (ACTIVE yapılır) dalları | `AccountServiceWhiteBoxTest.unfreeze_dallari` | Evet |
| `closeAccount` | WB-41: status == CLOSED true (red) / false (CLOSED yapılır) dalları | `AccountServiceWhiteBoxTest.close_dallari` | Evet |
| `closeAccount` | WB-42: bakiye kontrolü için dal yok → bakiyeli hesap kapatılmamalı | `AccountServiceWhiteBoxTest.close_bakiyeKontroluYok` | Dal kodda yok → H-06 |
| `calculateInterest` | WB-43: requireActive false dalı (FROZEN) → reddedilir | `AccountServiceWhiteBoxTest.interest_aktifDegil` | Evet |
| `calculateInterest` | WB-44: tamsayı aritmetiği → 100,00 TL STANDARD için faiz 0,25 olmalı | `AccountServiceWhiteBoxTest.interest_tamsayiBolmesi` | Evet, hatalı davranış → H-10 |
| `getTransactionHistory` | WB-45: hesap var/yok dalları | `AccountServiceWhiteBoxTest.history_dallari` | Evet |
| `getSummary` | WB-46: FAILED kayıt toplama girmez, sayıya girer (SUCCESS false dalı) | `TransactionServiceWhiteBoxTest.getSummary_failedKayitToplamaGirmez` | Evet |
| `getDailyWithdrawalTotal` | WB-47: FAILED çekim denemeleri günlük toplama girmez | `TransactionServiceWhiteBoxTest.getDailyWithdrawalTotal_failedSayilmaz` | Evet |

---

## 4. TDD Uygulaması

- **Özellik:** Hesap özeti — `GET /api/accounts/{accountNumber}/summary`. Yanıt:
  `AccountSummary(accountNumber, totalDeposited, totalWithdrawn, transactionCount)`.
  Kurallar: toplamlara yalnızca `SUCCESS` durumundaki `DEPOSIT` / `WITHDRAWAL` işlemleri girer;
  transfer ve faiz toplamlara girmez ama işlem sayısına girer; dondurulmuş/kapalı hesabın özeti
  sorgulanabilir; olmayan hesap için 404 döner.
- **Kırmızı (Red):** `src/test/java/tr/edu/sakarya/bil002/tdd/HesapOzetiTest.java` içinde TDD-01 … TDD-05
  (MockMvc) yazıldı. Endpoint olmadığı için 5 testin 4'ü `Status expected:<200> but was:<404>` ile
  kırmızı oldu (çıktı: [`docs/tdd/red-cikti.txt`](tdd/red-cikti.txt)). TDD-05 (olmayan hesap → 404)
  tesadüfen geçti, çünkü eşlenmemiş yol da 404 döner; bu testin anlamı yeşil aşamadan sonra oluşur.
- **Yeşil (Green):** Testleri geçiren en küçük değişiklik: `AccountController`'a yeni endpoint
  eklendi, toplamlar doğrudan controller içinde işlem geçmişi üzerinden hesaplandı (25 satır, yalnızca
  bu dosya). 5/5 test geçti.
- **Yeniden düzenleme (Refactor):** Hesaplama iş katmanına taşındı: `AccountSummary` record'u (dto),
  `TransactionService.getSummary` + `sumSuccessful(List, TransactionType)` yardımcı metodu,
  `AccountService.getSummary` (hesap yoksa `AccountNotFoundException` → 404). Controller tek satıra
  indi. Testler değişmeden yeşil kaldı; Checkstyle temiz.
- **İlgili commit'ler:**
  - Red: [`08720d3`](https://github.com/TalhaDogan8492/bil002-bankaccount/commit/08720d3) `test(red): hesap ozeti icin basarisiz test`
  - Green: [`4b5428a`](https://github.com/TalhaDogan8492/bil002-bankaccount/commit/4b5428a) `feat(green): hesap ozeti endpoint'i`
  - Refactor: [`3d0d70c`](https://github.com/TalhaDogan8492/bil002-bankaccount/commit/3d0d70c) `refactor: ozet hesaplamasini TransactionService'e tasi`
  - Sonrasında: `31daedb` (FAILED dalı için beyaz kutu testi), `e2d4e4a` (özellik için BDD senaryoları),
    API-37 (entegrasyon) ve Postman isteği.

`src/main` altında bu özellik dışında hiçbir değişiklik yapılmadı; kasıtlı hatalar düzeltilmedi.

---

## 5. BDD Senaryoları

Cucumber 7.18 + Spring (`src/test/resources/features/`, adımlar `src/test/java/tr/edu/sakarya/bil002/bdd/`).
Feature dosyaları İngilizce anahtar kelimeler ve Türkçe adım metinleriyle yazıldı. Hatayı yakalayan
senaryolar veya `Examples` blokları `@hata` ile etiketlendi. Ortak durum `@ScenarioScope`'lu
`SenaryoBaglami` sınıfında tutulur: hesap takma adları (ör. "Ayşe") gerçek hesap numaralarına
eşlenir ve ret gerekçesi ("geçersiz girdi", "hesap bulunamadı", "hesap durumu uygun değil", "bakiye
veya limit yetersiz") istisna türünden çıkarılır.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| `hesap_acma.feature` | 10 | Geçerli/geçersiz ad ve tür, başlangıç bakiyesi (Scenario Outline) | 9 ✔, 1 ✘ `@hata` (H-08) |
| `para_yatirma.feature` | 14 | Geçerli yatırma, 0/negatif tutar, ACTIVE olmayan hesap, tür bazlı limit sınırları, FAILED kaydı | 12 ✔, 2 ✘ `@hata` (H-01, H-09) |
| `para_cekme.feature` | 12 | Geçerli çekim, tam bakiye, yetersiz bakiye, dondurulmuş hesap, günlük limit (STANDARD/PREMIUM), FAILED kaydı | 8 ✔, 4 ✘ `@hata` (H-02, H-03, H-09, H-11) |
| `transfer.feature` | 9 | Başarılı transfer, aynı hesap, aktif olmayan gönderen/alıcı, kurala aykırı transferde iki bakiyenin korunması | 7 ✔, 2 ✘ `@hata` (H-04, H-05) |
| `hesap_durumu.feature` | 13 | İzin verilen ve verilmeyen durum geçişleri, bakiyeli hesabı kapatma | 9 ✔, 4 ✘ `@hata` (H-06, H-07) |
| `faiz.feature` | 8 | STANDARD %3 / PREMIUM %5 aylık faiz, kuruşa yuvarlama (§5.8 tablosu), aktif olmayan hesap | 5 ✔, 3 ✘ `@hata` (H-10) |
| `hesap_ozeti.feature` | 3 | TDD özelliği: toplamlar, transfer/faiz hariç tutulması, olmayan hesap | 3 ✔ |
| `ornek_senaryo.feature` | 2 | Şablondaki örnek (değerlendirmeye sayılmaz) | 2 ✔ |

Toplam 71 senaryo çalıştırıldı (Scenario Outline örnek satırları ayrı sayılır): 55 geçti,
16 `@hata` senaryosu hatayı yakaladı. Cucumber HTML raporu `target/cucumber-report.html`:

![Cucumber raporu](img/cucumber-rapor.png)

---

## 6. Entegrasyon ve API Testleri

### 6.1 MockMvc entegrasyon testleri

`integration/` altında 46 test (`@SpringBootTest` + `@AutoConfigureMockMvc`, gerçek H2 veritabanı).
Her hata yanıtında `ApiTestBase.hataGovdesi(kod)` ile GEREKSINIMLER §7'deki gövde (`timestamp`,
`status`, `error`, `message`, `path`) doğrulanır.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | POST | `/api/accounts` | 201 | 201 | ✔ |
| API-02 | POST | `/api/accounts` | 201 | 201 | ✔ |
| API-03 | POST | `/api/accounts` | 400 | 400 | ✔ |
| API-04 | POST | `/api/accounts` | 400 | 400 | ✔ |
| API-05 | POST | `/api/accounts` | 400 | 400 | ✔ |
| API-06 | POST | `/api/accounts` | 400 | 201 | ✘ H-08 |
| API-07 | GET | `/api/accounts` | 200 | 200 | ✔ |
| API-08 | GET | `/api/accounts/{no}` | 200 | 200 | ✔ |
| API-09 | GET | `/api/accounts/{no}` | 404 | 200 | ✘ H-15 |
| API-10 | POST | `/api/accounts/{no}/deposit` | 200 | 200 | ✔ |
| API-11 | POST | `/api/accounts/{no}/deposit` | 400 | 400 | ✔ |
| API-12 | POST | `/api/accounts/{no}/deposit` | 400 | 400 | ✔ |
| API-13 | POST | `/api/accounts/{no}/deposit` | 400 | 200 | ✘ H-01 |
| API-14 | POST | `/api/accounts/{no}/deposit` | 404 | 404 | ✔ |
| API-15 | POST | `/api/accounts/{no}/deposit` | 409 | 409 | ✔ |
| API-16 | POST | `/api/accounts/{no}/deposit` | 422 | 422 | ✔ |
| API-17 | POST | `/api/accounts/{no}/withdraw` | 200 | 200 | ✔ |
| API-18 | POST | `/api/accounts/{no}/withdraw` | 400 | 400 | ✔ |
| API-19 | POST | `/api/accounts/{no}/withdraw` | 422 | 422 | ✔ |
| API-20 | POST | `/api/accounts/{no}/withdraw` | 422 | 422 | ✔ |
| API-21 | POST | `/api/accounts/{no}/withdraw` | 404 | 404 | ✔ |
| API-22 | POST | `/api/accounts/{no}/withdraw` | 409 | 200 | ✘ H-03 |
| API-23 | POST | `/api/accounts/{no}/withdraw` | 200 | 422 | ✘ H-02 |
| API-24 | POST | `/api/accounts/{no}/freeze` | 200 | 200 | ✔ |
| API-25 | POST | `/api/accounts/{no}/freeze` | 409 / 404 | 409 / 404 | ✔ |
| API-26 | POST | `/api/accounts/{no}/freeze` | 409 | 200 | ✘ H-07 |
| API-27 | POST | `/api/accounts/{no}/unfreeze` | 200 | 200 | ✔ |
| API-28 | POST | `/api/accounts/{no}/unfreeze` | 409 / 404 | 409 / 404 | ✔ |
| API-29 | POST | `/api/accounts/{no}/close` | 200 | 200 | ✔ |
| API-30 | POST | `/api/accounts/{no}/close` | 409 / 404 | 409 / 404 | ✔ |
| API-31 | POST | `/api/accounts/{no}/close` | 409 | 200 | ✘ H-06 |
| API-32 | POST | `/api/accounts/{no}/interest` | 200 | 200 | ✔ |
| API-33 | POST | `/api/accounts/{no}/interest` | 409 / 404 | 409 / 404 | ✔ |
| API-34 | POST | `/api/accounts/{no}/interest` | 200 | 200 (bakiye 1004.0) | ✘ H-10 |
| API-35 | GET | `/api/accounts/{no}/transactions` | 200 | 200 | ✔ |
| API-36 | GET | `/api/accounts/{no}/transactions` | 404 | 404 | ✔ |
| API-37 | GET | `/api/accounts/{no}/summary` | 200 / 404 | 200 / 404 | ✔ |
| API-38 | POST | `/api/transactions/transfer` | 200 | 200 | ✔ |
| API-39 | POST | `/api/transactions/transfer` | 400 | 400 | ✔ |
| API-40 | POST | `/api/transactions/transfer` | 400 | 400 | ✔ |
| API-41 | POST | `/api/transactions/transfer` | 404 | 404 | ✔ |
| API-42 | POST | `/api/transactions/transfer` | 409 | 409 | ✔ |
| API-43 | POST | `/api/transactions/transfer` | 422 | 422 | ✔ |
| API-44 | POST | `/api/transactions/transfer` | 400 | 200 | ✘ H-04 |
| API-45 | POST | `/api/transactions/transfer` | 409 | 200 | ✘ H-05 |
| API-46 | GET | `/api/transactions/{no}` | 200 / 404 | 200 / 404 | ✔ |

### 6.2 Postman koleksiyonu

[`docs/postman/bankaccount.postman_collection.json`](postman/bankaccount.postman_collection.json):
41 istek, 8 klasör (Hesaplar, Para Yatırma, Para Çekme, Transfer, İşlem Geçmişi / Özet, Faiz,
Durum Geçişleri, Hesap Kapatma). Her istekte `pm.test` ile durum kodu ve JSON yanıt, gerekli
yerlerde bakiye / durum / hata gövdesi doğrulanır. Hesap numaraları `pm.environment.set` ile
`hesapNo`, `hesapNo2`, `hesapNo3` değişkenlerinde taşınır. İki ortam dosyası vardır:
`BIL002-Yerel` (`http://localhost:8080`) ve `BIL002-Canli` (`https://lab.mykucukkara.com/s/<TOKEN>`;
token depoya konmadı). Hatayı yakalaması beklenen istekler `[H-xx]` önekiyle adlandırıldı.

**Yerel servis:** Koleksiyonun istek akışı sırayla çalıştırıldı. 41 isteğin 33'ü beklenen kodu döndürdü;
farklı dönen 8 isteğin hepsi `[H-xx]` önekli: H-15, H-08, H-01, H-04, H-07, H-03, H-05, H-06. H-10
isteği 200 döndüğü için kod eşleşir ama bakiye `pm.test`'i kırmızıdır.

**Canlı servis:** Koleksiyon `BIL002-Canli` ortamıyla Collection Runner'da tek iterasyonla çalıştırıldı
(41 istek, 125 `pm.test`, süre 9,75 sn, ortalama yanıt 147 ms, hata/çökme 0). 125 testin 110'u geçti,
15'i kırmızı. Kırmızı testler 10 istekte:

| İstek | Canlıda dönen | Açıklama |
|---|---|---|
| `[H-15] API-09` | 200, boş gövde | 404 beklenir (3 test) |
| `[H-08] API-06` | 200 | Negatif başlangıç bakiyesi kabul edildi |
| `[H-01] API-13` | 200 | 0 TL yatırma kabul edildi |
| `[H-04] API-44` | 200 | Aynı hesaba transfer kabul edildi |
| `[H-10] API-34` | 200, bakiye 1002 | 1002,50 beklenir; kuruş kesildi |
| `[H-07] API-26` | 200 | Dondurulmuş hesap yeniden donduruldu |
| `[H-03] API-22` | 200 | Dondurulmuş hesaptan çekim yapıldı |
| `[H-05] API-45` | 200 | Dondurulmuş alıcıya transfer yapıldı |
| `[H-06] API-31` | 200 | Bakiyeli hesap kapatıldı |
| `API-37` Hesap özeti (TDD) | 404 (4 test) | Uç nokta canlı serviste yok |

Dokuz `[H-xx]` isteği yerel koşudaki sonucun aynısını verdi; hatalar canlı serviste de mevcut.
`API-37` farklıdır: `GET /api/accounts/{no}/summary` bu projede TDD ile eklenen yeni özelliktir
(Bölüm 4). Canlı servis değiştirilmemiş kodu çalıştırdığı için bu uç nokta orada yoktur ve 404
döner. Yani bu kırmızı sonuç bir hata değil, beklenen bir farktır. Diğer 31 isteğin tüm testleri geçti.

![Postman Collection Runner – canlı servis](img/postman-canli.png)

_Görüntü Grid görünümünden alındı; istek adresleri (ve içindeki token) görünmez._

---

## 7. Performans Testi Sonuçları

Plan: [`performans/bankaccount-yuk-testi.jmx`](../performans/bankaccount-yuk-testi.jmx) (JMeter 5.6.3,
GUI'siz çalıştırma: `performans/calistir.ps1`). Senaryolar:

1. **Para yatırma + bakiye sorgulama:** 50 kullanıcı, 10 sn rampa, 60 sn süre. Her kullanıcı kendi hesabını açar,
   döngüde 10 TL yatırır ve bakiyesini sorgular (100–300 ms düşünme süresi). Her sorguda bakiyenin
   o kullanıcının başarılı yatırmalarının toplamına eşit olduğu JSR223 assertion ile doğrulanır.
2. **Aynı hesaba eşzamanlı yatırma:** 50 kullanıcı × 20 tekrar, Synchronizing Timer ile 50 istek aynı
   anda, her biri 1 TL.
3. **Aynı iki hesap arasında eşzamanlı transfer:** 50 kullanıcı × 20 tekrar, A→B ve B→A 1'er TL
   (A ve B 10.000'er TL ile başlar).
4. **Tutarlılık kontrolü (tearDown):** son bakiyeler başarılı yanıt sayılarıyla karşılaştırılır,
   A+B toplamının 20.000 TL kalması (para korunumu, R-4.6, G-5) ve hesap numaralarının
   benzersizliği (R-1.5) kontrol edilir.

### 7.1 Yerel servis (Windows 11, JDK 17, H2 bellek içi)

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| 1 - Para yatırma (10 TL) | 50 | 3.0 | 4 | 113.6 | 0,00 |
| 1 - Bakiye sorgulama | 50 | 2.0 | 3 | 113.8 | 0,00 |
| 2 - Aynı hesaba eşzamanlı yatırma | 50 (× 20) | 10.2 | 14 | 2309.5 | 0,00 |
| 3 - Eşzamanlı transfer (A→B + B→A) | 50 (× 20) | 11.9 | 19 | 2475.3 | 0,00 |

Toplam 16.572 istek, 63 sn, ortalama 263 istek/sn. HTTP düzeyinde hata oranı %0 (tek "hata" bilinçli
olarak başarısız işaretlenen tutarlılık kontrolüdür). Ayrıntılı tablo: `performans/sonuclar/yerel/ozet.md`,
HTML pano: `performans/sonuclar/yerel/rapor/index.html`.

![JMeter yerel pano](img/jmeter-yerel-pano.png)

Tutarlılık kontrolü (`performans/sonuclar/yerel/tutarlilik.txt`):

```
S2 ortak hesap (1000 basarili x 1 TL)    gercek=176.0        beklenen=1000         TUTARSIZ
S3 hesap A (A->B 1000, B->A 1000)        gercek=10034.0      beklenen=10000        TUTARSIZ
S3 hesap B                               gercek=10048.0      beklenen=10000        TUTARSIZ
S3 A + B toplami (para korunumu)         gercek=20082.0      beklenen=20000        TUTARSIZ
Hesap sayisi: 61, ayni numarali hesap: 0
```

### 7.2 Canlı servis

Aynı plan, aynı parametrelerle `https://lab.mykucukkara.com/s/<TOKEN>` adresindeki izole örneğe
karşı çalıştırıldı (`.\performans\calistir.ps1 -Hedef canli`, 8 Aralık 2026 16:52). Token sonuç
dosyalarına yazılmadı; JTL'de URL sütunu kapalı.

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| 1 - Para yatırma (10 TL) | 50 | 118.9 | 138 | 72.0 | 0,00 |
| 1 - Bakiye sorgulama | 50 | 117.3 | 137 | 72.1 | 0,00 |
| 2 - Aynı hesaba eşzamanlı yatırma | 50 (× 20) | 165.8 | 212 | 210.5 | 0,00 |
| 3 - Eşzamanlı transfer (A→B + B→A) | 50 (× 20) | 171.5 | 230 | 238.3 | 0,00 |

Toplam 11.598 istek, 76 sn, ortalama 153 istek/sn, en kısa yanıt 69 ms, en uzun 520 ms. HTTP
düzeyinde hata oranı yine %0. Ayrıntı: `performans/sonuclar/canli/ozet.md`, HTML pano:
`performans/sonuclar/canli/rapor/index.html`.

![JMeter canlı pano](img/jmeter-canli-pano.png)

Tutarlılık kontrolü (`performans/sonuclar/canli/tutarlilik.txt`):

```
S2 ortak hesap (1000 basarili x 1 TL)    gercek=314.0        beklenen=1000         TUTARSIZ
S3 hesap A (A->B 1000, B->A 1000)        gercek=9970.0       beklenen=10000        TUTARSIZ
S3 hesap B                               gercek=10082.0      beklenen=10000        TUTARSIZ
S3 A + B toplami (para korunumu)         gercek=20052.0      beklenen=20000        TUTARSIZ
Hesap sayisi: 106, ayni numarali hesap: 0
```

Not: Canlı örnekte ilk deneme, JMeter yanlış Java sürümüyle (25) açıldığı için tutarlılık adımında
durdu; o denemenin hesapları da örnekte kaldığından hesap sayısı 106'dır. Betik artık JDK 17–21
seçiyor.

### 7.3 Yorum

- **Darboğaz yok:** Bu yükte yanıt süreleri çok düşük (ortalama 2–12 ms, 90p ≤ 19 ms) ve hiçbir
  istek zaman aşımına uğramadı. Eşzamanlı senaryolarda (2, 3) süreler 5–6 kat artıyor: 50 isteğin aynı
  anda gelmesi bağlantı havuzunda ve H2'de kısa kuyruklar oluşturuyor, ama 90p yine 20 ms'nin altında.
  Ölçülen throughput (2.300 istek/sn) senaryo 2'de istekler aynı anda bırakıldığı için anlık değerdir.
- **Canlı serviste de darboğaz yok, süreyi ağ belirliyor:** Ortalama ~120 ms, ama en kısa yanıt bile
  69–95 ms; yani sürenin neredeyse tamamı ağ gidiş-dönüşü ve ters vekil (proxy). Yerel ile fark
  (~115 ms) tüm isteklerde sabit; yük arttıkça büyümüyor. Eşzamanlı senaryolarda ortalama 166–176 ms,
  90p ≤ 230 ms, maksimum 520 ms: 50 eşzamanlı istekte hafif kuyruklanma var ama zaman aşımı veya hata
  yok. Throughput'un yerelden düşük olması (S1'de 72 / 114 istek/sn) sunucu kapasitesinden değil,
  her kullanıcının bir sonraki isteği yanıtı bekleyerek göndermesinden (kapalı döngü) kaynaklanıyor.
- **Eşzamanlılık bir hataya yol açtı (H-16, Kritik), yerelde ve canlıda:** Tüm istekler `200 OK` döndüğü hâlde
  - aynı hesaba 1.000 başarılı 1 TL yatırmanın sonunda bakiye yerelde **176 TL**, canlıda **314 TL**
    (beklenen 1.000 TL): yatırmaların %82'si / %69'u kayboldu;
  - transferlerden sonra A+B toplamı yerelde **20.082 TL**, canlıda **20.052 TL** (beklenen 20.000 TL):
    sistem **yoktan para yarattı**; A ve B ayrı ayrı da tutarsız.
  Canlıda kayıp oranının biraz düşük olması, ağ gecikmesinin istekleri zamana yaymasıyla açıklanabilir;
  hata ortamdan bağımsız olarak tekrarlanabiliyor.
  Neden: `deposit`/`transfer` bakiyeyi okuyup Java'da değiştirip geri yazıyor; `@Transactional`
  READ_COMMITTED yalıtımda iki işlem aynı eski bakiyeyi okuyabiliyor ve sonra yazan, öncekinin
  güncellemesini eziyor (kayıp güncelleme). `Account` varlığında `@Version` (iyimser kilit) ya da
  `PESSIMISTIC_WRITE` kilidi yok. Senaryo 1'de her kullanıcı kendi hesabını kullandığı için aynı
  sorun görünmedi (0 tutarsız bakiye): hata yalnızca **paylaşılan** hesaplarda ortaya çıkıyor.
- **Benzersiz numara (R-1.5):** Yerelde 61, canlıda 106 hesap açıldı, tekrar eden numara yok. Rastgele üreteçte
  benzersizlik kontrolü yine de eksik (H-12); bu ölçekte çakışma olasılığı ihmal edilebilir.
- Bu hata kara kutu, beyaz kutu, BDD ve MockMvc testlerinde **görünmedi**, çünkü hepsi istekleri
  sırayla gönderir. Yalnızca eşzamanlı yük testi ortaya çıkardı.

---

## 8. CI/CD Pipeline

`.github/workflows/ci.yml` (adımlar değiştirilmedi): checkout → JDK 17 → Maven cache →
**Checkstyle** (`mvn -B checkstyle:check`) → derleme → **testler** (`mvn test -DexcludedGroups=hata`,
zorunlu) → sonuçları ayır → **`@hata` testleri** (`mvn test -Dgroups=hata`, `continue-on-error`) →
`@hata` özeti (GitHub Summary) → JaCoCo raporu → artefaktlar (JaCoCo, Surefire XML, Checkstyle).

Son commit'teki çalışma **yeşil** (https://github.com/TalhaDogan8492/bil002-bankaccount/actions). Zorunlu adımda 196 test geçiyor;
`@hata` adımında 61 test hatayı yakalayıp kırmızı oluyor. "Annotations: 1 error"
uyarısı bu `continue-on-error` adımına aittir ve beklenen davranıştır.

![GitHub Actions çalışması](img/ci-calisma.png)

Her çalışmanın Summary sayfasına `@hata` adımının sonucu yazılır. Aşağıdaki çalışmada (#12) 61 `@hata`
testinin 61'i de hatayı yakalayıp kırmızı oldu. Geçen `@hata` testi 0, yani kasıtlı hatalardan
düzeltilmiş görünen yok. Bir hata kodda düzeltilirse ilgili test yeşile döner ve bu sayı artar.

![GitHub Actions Summary – @hata özeti](img/ci-hata-ozeti.png)

---

## 9. Bulunan Hatalar

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------------------|---------------|
| H-01 | 0 TL yatırma kabul ediliyor (R-2.2) | EP, BVA, beyaz kutu, BDD, API | Orta |
| H-02 | Bakiyenin tamamı çekilemiyor (R-3.4) | BVA, beyaz kutu, BDD, API | Orta |
| H-03 | FROZEN / CLOSED hesaptan para çekilebiliyor (R-3.3) | EP, beyaz kutu, BDD, API | Yüksek |
| H-04 | Aynı hesaba transfer kabul ediliyor (R-4.4) | Karar tablosu, beyaz kutu, BDD, API | Yüksek |
| H-05 | Hedef hesabın durumu kontrol edilmiyor: dondurulmuş/kapalı hesaba transfer yapılabiliyor (R-4.3, G-5) | Karar tablosu, beyaz kutu, BDD, API, statik analiz (PMD) | Kritik |
| H-06 | Bakiyesi olan hesap kapatılabiliyor (R-7.2) | Durum geçişi, beyaz kutu, BDD, API | Kritik |
| H-07 | Dondurulmuş hesap tekrar dondurulabiliyor (R-5.1) | Durum geçişi, beyaz kutu, BDD, API | Orta |
| H-08 | Negatif başlangıç bakiyesiyle hesap açılabiliyor (R-1.4) | EP, beyaz kutu, BDD, API | Yüksek |
| H-09 | Reddedilen işlemler FAILED olarak kaydedilmiyor (R-2.7, R-3.8, R-9.2) | EP, BDD | Düşük |
| H-10 | Faiz hesabında kuruşlar atılıyor (R-8.3, R-8.4) | EP (§5.8 tablosu), beyaz kutu, BDD, API | Kritik |
| H-11 | PREMIUM hesaptan günde tam 20.000 TL çekilemiyor (§3, R-3.5) | BVA, beyaz kutu, BDD | Orta |
| H-12 | Hesap numarası benzersizliği garanti edilmiyor (R-1.5) | Beyaz kutu (yalnızca) | Yüksek |
| H-13 | NaN tutar doğrulamadan geçiyor (R-2.2, G-4) | Beyaz kutu (yalnızca) | Yüksek |
| H-14 | Günlük çekim limiti önceki günlerin çekimlerini de sayıyor (§3, G-6) | Beyaz kutu (yalnızca) | Yüksek |
| H-15 | Olmayan hesap sorgusu 404 yerine 200 ve boş gövde dönüyor (R-10.2, §7) | API (yalnızca) | Orta |
| H-16 | Eşzamanlı isteklerde kayıp güncelleme: bakiye yanlış, transferde para yaratılıyor (R-2.5, R-4.6, G-5) | Performans (yalnızca) | Kritik |

Etki seviyeleri ödev rehberindeki tanımlara göre verildi: **Kritik** para kaybı veya yanlış bakiye,
**Yüksek** iş kuralının atlanması, **Orta** sınır değerde yanlış davranış veya yanlış hata kodu,
**Düşük** kayıt/tutarlılık eksikleri. H-14 kural gereği "sınır davranışı" sayılabilirdi; müşteri ilk
günden sonra limite kalıcı olarak takıldığı için Yüksek verildi.

### Hata ayrıntıları

#### H-01 — 0 TL yatırma kabul ediliyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-2.2 |
| Yeniden üretme | 1. `POST /api/accounts` `{"ownerName":"Ali","accountType":"STANDARD","initialBalance":100}`<br>2. `POST /api/accounts/{no}/deposit` `{"amount":0}` |
| Beklenen | 400 Bad Request; bakiye 100, işlem kaydı yok |
| Gerçekleşen | 200 OK; bakiye 100 ama 0 TL'lik DEPOSIT/SUCCESS kaydı oluşur |
| Kök neden | `AccountService.java:80` koşulu `amount < 0` |
| Yakalayan test | JUnit: `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli` (EP-02), `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri` (BVA-01), `AccountControllerIntegrationTest.deposit_sifir_400` (API-13), `AccountServiceWhiteBoxTest.deposit_tutarSifir` (WB-14)<br>BDD: para_yatirma.feature: "Sıfır veya negatif tutar yatırılamaz" (Sıfır tutar)<br>Postman: `[H-01] API-13 0 TL yatır → 400 (R-2.2)` |
| Teknik | EP, BVA, beyaz kutu, BDD, API |
| Etki seviyesi | **Orta** |

#### H-02 — Bakiyenin tamamı çekilemiyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-3.4 |
| Yeniden üretme | 1. 1.000 TL bakiyeli STANDARD hesap aç<br>2. `POST /withdraw` `{"amount":1000}` |
| Beklenen | 200 OK; bakiye 0 |
| Gerçekleşen | 422 "Yetersiz bakiye"; bakiye 1.000 |
| Kök neden | `AccountService.java:207` koşulu `amount >= bakiye` |
| Yakalayan test | JUnit: `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli` (BVA-05), `HesapVeParaIslemleriBlackBoxTest.withdraw_birKurusBakiye_tamamiCekilir` (BVA-18), `AccountControllerIntegrationTest.withdraw_tamBakiye_200` (API-23), `AccountServiceWhiteBoxTest.withdraw_tamBakiyeSiniri` (WB-21)<br>BDD: para_cekme.feature: "Bakiyenin tamamı çekilebilir" |
| Teknik | BVA, beyaz kutu, BDD, API |
| Etki seviyesi | **Orta** |

#### H-03 — FROZEN / CLOSED hesaptan para çekilebiliyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-3.3 |
| Yeniden üretme | 1. 1.000 TL bakiyeli hesap aç<br>2. `POST /freeze`<br>3. `POST /withdraw` `{"amount":100}` |
| Beklenen | 409 Conflict; bakiye 1.000 |
| Gerçekleşen | 200 OK; bakiye 900. H-06 ile birlikte kapalı hesaptan da çekim yapılabiliyor (WB-27) |
| Kök neden | `withdraw` (`AccountService.java:93-106`) `requireActive` çağırmıyor |
| Yakalayan test | JUnit: `HesapVeParaIslemleriBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli` (EP-24), `AccountControllerIntegrationTest.withdraw_dondurulmus_409` (API-22), `AccountServiceWhiteBoxTest.withdraw_durumKontroluYok` (WB-26), `AccountServiceWhiteBoxTest.withdraw_kapaliHesaptanCekim` (WB-27)<br>BDD: para_cekme.feature: "Dondurulmuş hesaptan para çekilemez"<br>Postman: `[H-03] API-22 Dondurulmuş hesaptan çek → 409 (R-3.3)` |
| Teknik | EP, beyaz kutu, BDD, API |
| Etki seviyesi | **Yüksek** |

#### H-04 — Aynı hesaba transfer kabul ediliyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-4.4 |
| Yeniden üretme | 1. 1.000 TL bakiyeli hesap aç<br>2. `POST /api/transactions/transfer` `{"fromAccount":no,"toAccount":no,"amount":100}` |
| Beklenen | 400 Bad Request |
| Gerçekleşen | 200 OK "Transfer başarılı" |
| Kök neden | `transfer` içinde `fromAccount == toAccount` kontrolü yok |
| Yakalayan test | JUnit: `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli` (KT-05), `TransactionControllerIntegrationTest.transfer_ayniHesap_400` (API-44), `AccountServiceWhiteBoxTest.transfer_ayniHesapDaliYok` (WB-34)<br>BDD: transfer.feature: "Aynı hesaba transfer yapılamaz"<br>Postman: `[H-04] API-44 Aynı hesaba transfer → 400 (R-4.4)` |
| Teknik | Karar tablosu, beyaz kutu, BDD, API |
| Etki seviyesi | **Yüksek** |

#### H-05 — Hedef hesabın durumu kontrol edilmiyor: dondurulmuş/kapalı hesaba transfer yapılabiliyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-4.3, G-5 |
| Yeniden üretme | 1. A (1.000 TL) ve B (0 TL) hesaplarını aç<br>2. B için `POST /close` (veya `/freeze`)<br>3. A→B 100 TL transfer |
| Beklenen | 409 Conflict; A 1.000, B 0 |
| Gerçekleşen | 200 OK; A 900, B 100: para kapalı/dondurulmuş hesaba geçer |
| Kök neden | `validateTransferParties` (`AccountService.java:200-204`) yalnızca kaynağı kontrol ediyor; `target` kullanılmıyor |
| Yakalayan test | JUnit: `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli` (KT-03), `TransferKararTablosuBlackBoxTest.transfer_hedefKapali_reddedilmeli` (KT-04), `TransactionControllerIntegrationTest.transfer_kapaliHedef_409` (API-45), `AccountServiceWhiteBoxTest.transfer_hedefDurumuKontrolEdilmiyor` (WB-33)<br>BDD: transfer.feature: "Aktif olmayan hesapla transfer yapılamaz" (Alıcı hesap aktif değil)<br>Postman: `[H-05] API-45 Dondurulmuş alıcıya transfer → 409 (R-4.3)`<br>Statik: PMD `UnusedFormalParameter` (AccountService.java:200) |
| Teknik | Karar tablosu, beyaz kutu, BDD, API, statik analiz (PMD) |
| Etki seviyesi | **Kritik** |

#### H-06 — Bakiyesi olan hesap kapatılabiliyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-7.2 |
| Yeniden üretme | 1. 500 TL bakiyeli hesap aç<br>2. `POST /close` |
| Beklenen | 409 Conflict; hesap ACTIVE, bakiye 500 |
| Gerçekleşen | 200 OK; hesap CLOSED, 500 TL kapalı hesapta kalır (FROZEN hesapta da aynı, ST-08) |
| Kök neden | `closeAccount` (`AccountService.java:155-164`) bakiye kontrolü yapmıyor |
| Yakalayan test | JUnit: `DurumGecisBlackBoxTest.aktifHesap_bakiyeliKapatma_reddedilmeli` (ST-04), `DurumGecisBlackBoxTest.aktifHesap_birKurusBakiyeliKapatma_reddedilmeli` (ST-04b), `DurumGecisBlackBoxTest.dondurulmusHesap_bakiyeliKapatma_reddedilmeli` (ST-08), `AccountControllerIntegrationTest.close_bakiyeli_409` (API-31), `AccountServiceWhiteBoxTest.withdraw_kapaliHesaptanCekim` (WB-27), `AccountServiceWhiteBoxTest.close_bakiyeKontroluYok` (WB-42)<br>BDD: hesap_durumu.feature: "Geçersiz durum geçişleri…" (Bakiyesi olan hesabı kapatma, 3 örnek)<br>Postman: `[H-06] API-31 Bakiyeli hesabı kapat → 409 (R-7.2)` |
| Teknik | Durum geçişi, beyaz kutu, BDD, API |
| Etki seviyesi | **Kritik** |

#### H-07 — Dondurulmuş hesap tekrar dondurulabiliyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-5.1 |
| Yeniden üretme | 1. Hesap aç<br>2. `POST /freeze`<br>3. `POST /freeze` |
| Beklenen | 409 Conflict |
| Gerçekleşen | 200 OK; durum FROZEN |
| Kök neden | `freezeAccount` (`AccountService.java:136`) yalnızca CLOSED durumunu reddediyor |
| Yakalayan test | JUnit: `DurumGecisBlackBoxTest.dondurulmusHesap_freeze_reddedilmeli` (ST-05), `AccountControllerIntegrationTest.freeze_zatenDondurulmus_409` (API-26), `AccountServiceWhiteBoxTest.freeze_zatenDondurulmus` (WB-39)<br>BDD: hesap_durumu.feature: "Geçersiz durum geçişleri…" (Zaten dondurulmuş hesabı dondurma)<br>Postman: `[H-07] API-26 Tekrar dondur → 409 (R-5.1)` |
| Teknik | Durum geçişi, beyaz kutu, BDD, API |
| Etki seviyesi | **Orta** |

#### H-08 — Negatif başlangıç bakiyesiyle hesap açılabiliyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-1.4 |
| Yeniden üretme | `POST /api/accounts` `{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-500}` |
| Beklenen | 400 Bad Request |
| Gerçekleşen | 201 Created; bakiye -500 |
| Kök neden | `createAccount` (`AccountService.java:53`) negatif değeri kontrol etmiyor |
| Yakalayan test | JUnit: `HesapVeParaIslemleriBlackBoxTest.createAccount_negatifBaslangic_reddedilmeli` (EP-16), `AccountControllerIntegrationTest.createAccount_negatifBakiye_400` (API-06), `AccountServiceWhiteBoxTest.createAccount_negatifBaslangicDaliYok` (WB-08)<br>BDD: hesap_acma.feature: "Negatif başlangıç bakiyesiyle hesap açılamaz"<br>Postman: `[H-08] API-06 Negatif başlangıç bakiyesi → 400 (R-1.4)` |
| Teknik | EP, beyaz kutu, BDD, API |
| Etki seviyesi | **Yüksek** |

#### H-09 — Reddedilen işlemler FAILED olarak kaydedilmiyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-2.7, R-3.8, R-9.2 |
| Yeniden üretme | 1. 100 TL bakiyeli hesap aç<br>2. `POST /withdraw` `{"amount":500}` (422)<br>3. `GET /api/accounts/{no}/transactions` |
| Beklenen | Geçmişte WITHDRAWAL/FAILED kaydı, `balanceAfter` = 100 |
| Gerçekleşen | Geçmiş boş |
| Kök neden | `TransactionService.record` (`:28-34`) her zaman SUCCESS yazar; ret yollarında çağrılmaz |
| Yakalayan test | JUnit: `HesapVeParaIslemleriBlackBoxTest.deposit_reddedilen_failedKaydiOlusur` (EP-19), `HesapVeParaIslemleriBlackBoxTest.withdraw_reddedilen_failedKaydiOlusur` (EP-27), `HesapVeParaIslemleriBlackBoxTest.history_basariliVeBasarisizHepsiDoner` (EP-37)<br>BDD: para_yatirma.feature ve para_cekme.feature: "Reddedilen … denemesi işlem geçmişine FAILED olarak yazılır" |
| Teknik | EP, BDD |
| Etki seviyesi | **Düşük** |

#### H-10 — Faiz hesabında kuruşlar atılıyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-8.3, R-8.4 |
| Yeniden üretme | 1. 1.000 TL bakiyeli STANDARD hesap aç<br>2. `POST /interest` |
| Beklenen | Faiz 2,50; bakiye 1.002,50 (PREMIUM 1.000 → 1.004,17; PREMIUM 2.500,50 → 2.510,92) |
| Gerçekleşen | Faiz 2,00; bakiye 1.002,00 (PREMIUM: 1.004,00 ve 2.510,50) |
| Kök neden | `AccountService.java:172` `getBalance().longValue() * annualRate / 100 / 12`: `long`/`int` bölmesi |
| Yakalayan test | JUnit: `HesapVeParaIslemleriBlackBoxTest.interest_standart1000` (EP-28), `HesapVeParaIslemleriBlackBoxTest.interest_premium1000` (EP-29), `HesapVeParaIslemleriBlackBoxTest.interest_premium2500_50` (EP-31), `HesapVeParaIslemleriBlackBoxTest.interest_islemKaydi` (EP-33), `AccountControllerIntegrationTest.interest_kurusYuvarlama_200` (API-34), `AccountServiceWhiteBoxTest.interest_tamsayiBolmesi` (WB-44)<br>BDD: faiz.feature: "Aylık faiz … kuruşa yuvarlanır" (Kuruş içeren örnekler, 3 örnek)<br>Postman: `[H-10] API-34 Faiz: STANDARD 1000 → 1002.50 (R-8.3)` |
| Teknik | EP (§5.8 tablosu), beyaz kutu, BDD, API |
| Etki seviyesi | **Kritik** |

#### H-11 — PREMIUM hesaptan günde tam 20.000 TL çekilemiyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | §3, R-3.5 |
| Yeniden üretme | 1. 30.000 TL bakiyeli PREMIUM hesap aç<br>2. `POST /withdraw` `{"amount":20000}` |
| Beklenen | 200 OK; bakiye 10.000 |
| Gerçekleşen | 422 "Günlük çekim limiti aşıldı: 20000.0 TL" |
| Kök neden | `AccountService.java:223` PREMIUM dalında `total >= limit` (STANDARD dalında `>`) |
| Yakalayan test | JUnit: `HesapVeParaIslemleriBlackBoxTest.withdraw_premiumGunlukLimit_tam20000` (BVA-14), `AccountServiceWhiteBoxTest.withdraw_gunlukLimitKontrol_premium` (WB-22)<br>BDD: para_cekme.feature: "Günlük çekim limiti…" (PREMIUM — tam limit) |
| Teknik | BVA, beyaz kutu, BDD |
| Etki seviyesi | **Orta** |

#### H-12 — Hesap numarası benzersizliği garanti edilmiyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-1.5 |
| Yeniden üretme | Beyaz kutu: `AccountService`'in `Random` alanı her çağrıda 1234567890 üretecek şekilde sabitlenir, iki hesap açılır |
| Beklenen | İkinci hesaba farklı numara (yeniden üretim) ya da hata |
| Gerçekleşen | İki hesap da 1234567890 numarasını alır |
| Kök neden | `generateAccountNumber` (`AccountService.java:234`) tekrar kontrolü yapmaz; `Account.java:24` sütununda `unique` yok. 9·10⁹ olası numarada ~100.000 hesapta çakışma olasılığı ≈ %43 (doğum günü problemi) |
| Yakalayan test | JUnit: `AccountServiceWhiteBoxTest.createAccount_cakisanNumaraUretilmemeli` (WB-09) |
| Teknik | Beyaz kutu (yalnızca) |
| Etki seviyesi | **Yüksek** |

#### H-13 — NaN tutar doğrulamadan geçiyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-2.2, G-4 |
| Yeniden üretme | Servis düzeyinde `accountService.deposit(no, Double.NaN)` |
| Beklenen | Ret (`IllegalArgumentException`), bakiye değişmez |
| Gerçekleşen | Kabul edilir, bakiye NaN olur |
| Kök neden | `AccountService.java:80` ve limit kontrolleri: NaN ile tüm karşılaştırmalar `false`. REST üzerinden Jackson `NaN`'ı reddettiği için şu an API'den tetiklenemiyor; başka bir istemci/servis katmanından çağrıda bakiye bozulur |
| Yakalayan test | JUnit: `AccountServiceWhiteBoxTest.deposit_tutarNaN` (WB-15) |
| Teknik | Beyaz kutu (yalnızca) |
| Etki seviyesi | **Yüksek** |

#### H-14 — Günlük çekim limiti önceki günlerin çekimlerini de sayıyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | §3, G-6 |
| Yeniden üretme | Beyaz kutu: 10.000 TL STANDARD hesaptan 4.000 TL çek, işlem kaydının zamanını düne çek, bugün yine 4.000 TL çek |
| Beklenen | Kabul (bugünkü toplam 4.000 ≤ 5.000), bakiye 2.000 |
| Gerçekleşen | 422 "Günlük çekim limiti aşıldı: 5000.0 TL" (dünkü 4.000 de sayıldı: 8.000 > 5.000) |
| Kök neden | `TransactionService.getDailyWithdrawalTotal` (`:59-66`) tarih filtresi yok: hesap ömrü boyunca toplam 5.000 / 20.000 TL'den fazla çekilemez |
| Yakalayan test | JUnit: `AccountServiceWhiteBoxTest.withdraw_dunkuCekimBugunuEtkilememeli` (WB-28) |
| Teknik | Beyaz kutu (yalnızca) |
| Etki seviyesi | **Yüksek** |

#### H-15 — Olmayan hesap sorgusu 404 yerine 200 ve boş gövde dönüyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-10.2, §7 |
| Yeniden üretme | `GET /api/accounts/1000000000` (var olmayan numara) |
| Beklenen | 404 Not Found + JSON hata gövdesi |
| Gerçekleşen | 200 OK, boş gövde |
| Kök neden | `AccountController.java:51` `.orElse(ResponseEntity.ok(null))`. Servis katmanında `getAccount` doğru (EP-40 geçiyor), hata yalnızca controller'da |
| Yakalayan test | JUnit: `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli` (API-09)<br>Postman: `[H-15] API-09 Olmayan hesap → 404 (R-10.2)` |
| Teknik | API (yalnızca) |
| Etki seviyesi | **Orta** |

#### H-16 — Eşzamanlı isteklerde kayıp güncelleme: bakiye yanlış, transferde para yaratılıyor

| Alan | Bilgi |
|------|-------|
| Gereksinim | R-2.5, R-4.6, G-5 |
| Yeniden üretme | JMeter: 50 kullanıcı aynı anda aynı hesaba 20'şer kez 1 TL yatırır; 50 kullanıcı aynı anda A↔B 1 TL transfer yapar (`performans/calistir.ps1`) |
| Beklenen | Ortak hesap 1.000 TL; A+B = 20.000 TL |
| Gerçekleşen | Tüm istekler 200 döndü ama ortak hesap yerelde 176 TL, canlıda 314 TL; A+B yerelde 20.082 TL, canlıda 20.052 TL |
| Kök neden | Bakiye oku-değiştir-yaz deseni (`AccountService.java:85, 101, 121-126`); `Account`'ta `@Version` veya satır kilidi yok |
| Yakalayan test | JMeter: `performans/bankaccount-yuk-testi.jmx`, thread grupları "2 - Ayni hesaba eszamanli yatirma", "3 - Ayni iki hesap arasi eszamanli transfer" ve tearDown "Bakiye tutarliligi (kayip guncelleme kontrolu)" |
| Teknik | Performans (yalnızca) |
| Etki seviyesi | **Kritik** |

---

## 10. Sonuç ve Değerlendirme

### Hangi teknik hangi tür hatayı buldu?

| Teknik | Bulduğu hatalar | Hata türü |
|--------|-----------------|-----------|
| Denklik sınıfları (EP) | H-01, H-03, H-08, H-09, H-10 | Eksik girdi/durum doğrulaması, yanlış hesaplama |
| Sınır değer analizi (BVA) | H-01, H-02, H-11 | Off-by-one: `<` / `<=`, `>` / `>=` karışıklığı |
| Karar tablosu | H-04, H-05 | Koşul kombinasyonlarında atlanan kontrol |
| Durum geçişi | H-06, H-07 | İzin verilmemesi gereken geçişler |
| Beyaz kutu | H-01…H-08, H-10…H-14 | Eksik dal, yanlış operatör, tamsayı aritmetiği; doğal yoldan ulaşılamayan durumlar |
| BDD | H-01…H-11 | Kara kutu bulgularının iş diliyle doğrulanması |
| API / entegrasyon (MockMvc + Postman) | H-01, H-02, H-03, H-04, H-05, H-06, H-07, H-08, H-10, **H-15** | Katmanlar arası eşleme, HTTP kodları |
| Performans (JMeter) | **H-16** | Eşzamanlılık, kayıp güncelleme |
| Statik analiz | H-05 (PMD); kod incelemesi tüm kök nedenleri doğruladı | Kullanılmayan parametre |

### Yalnızca belirli bir teknikle bulunabilen hatalar

- **H-12, H-13, H-14 yalnızca beyaz kutu ile:** Rastgele numara çakışması (Random'u sabitlemeden
  pratikte görülemez), NaN (JSON katmanı engelliyor) ve dünkü çekimler (testte "dün" oluşturmanın
  tek yolu kaydın zamanını değiştirmek). Kodu okumadan tasarlanan bir test bu durumlara ulaşamazdı.
- **H-15 yalnızca API düzeyinde:** Servis katmanı doğru çalışıyor (EP-40 yeşil); hata controller'ın
  `Optional`'ı HTTP yanıtına çevirdiği satırda. Servisi doğrudan çağıran testler bunu göremez.
- **H-16 yalnızca performans testiyle:** Diğer tüm testler istekleri sırayla gönderdiği için
  kayıp güncelleme hiç oluşmadı. Hatanın en ciddi sonucu (para yaratılması) yalnızca eşzamanlı yük
  altında ve bir tutarlılık kontrolüyle görülebildi. Yük testinde sadece yanıt süresine bakılsaydı
  hata yine kaçardı: tüm istekler 200 döndü ve hızlıydı.
- **H-05 statik analizle de bulundu:** PMD'nin "kullanılmayan parametre" uyarısı, bir iş kuralının
  hiç uygulanmadığının doğrudan işaretiydi.

### Çıkarımlar

- **%100 dal kapsamı doğruluk demek değil:** Service paketinde tüm dallar kapsandığı hâlde 16 hatanın
  15'inin kök nedeni bu katmanda (yalnızca H-15 controller'da). Hataların çoğu **eksik kontrol** (yazılmamış dal) olduğu için kapsam aracı
  bunları ölçemez; kapsamı yönlendiren gereksinim tabanlı (kara kutu) tasarım olmalı.
- Aynı hata birden çok teknikle bulunduğunda (ör. H-01: EP, BVA, beyaz kutu, BDD, API) her katman
  farklı bir bilgi ekledi: BVA sınırı, beyaz kutu kök nedeni (`amount < 0`), API ise kullanıcının
  gördüğü sonucu (200) kanıtladı.
- Test kurulumunda bir hatanın başka bir testi bozabileceği görüldü: tam bakiye çekimi (H-02) kurulum
  adımı olarak kullanılan testler yanlış nedenle kırmızı oldu; kurulumlar hatalı işlemlere
  dayanmayacak şekilde yeniden yazıldı.

### Projeye yeniden başlasaydık

- Eşzamanlılık testini en başta, küçük bir JUnit testi (ör. `ExecutorService` ile 50 eşzamanlı
  yatırma) olarak yazardık; H-16 JMeter'e kadar beklemeden ve CI'da otomatik olarak yakalanırdı.
- Statik analizi (PMD/SpotBugs) ilk adımda çalıştırırdık: tek bir uyarı bir kritik hataya götürdü.
- Para tutarları için G-1'e (kuruş) uygun olarak testlerde de `BigDecimal` karşılaştırması kullanırdık;
  `double` toleransı (G-2) kuruş hatalarını gizleyebilir.
- BDD senaryolarını kara kutu testlerinden önce, gereksinimlerden doğrudan yazardık; böylece aynı
  kurallar iki kez tasarlanmazdı.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

Repo: https://github.com/TalhaDogan8492/bil002-selenium-cucumber (Java 17, Maven, Selenium 4.49,
Cucumber-JVM 7.18.1, JUnit 5). Senaryolar Türkçe Gherkin ile yazıldı (`# language: tr`).

## K2.1 Seçilen Uygulama

- **Site / uygulama:** Swag Labs — https://www.saucedemo.com
- **Neden seçildi:** Otomasyon pratiği için yayımlanmış, herkese açık ve kararlı bir demo mağaza.
  Giriş, katalog, sepet ve üç adımlı ödeme sayfaları birbirine bağlı; bu yüzden tek bir alışveriş
  akışı uçtan uca sınanabiliyor. Öğelerde `data-test` öznitelikleri olduğu için locator'lar görünüm
  değişikliklerine dayanıklı. CAPTCHA, 2FA ve gerçek ödeme yok. Yalnızca sitenin giriş sayfasında
  yayımladığı demo kullanıcıları kullanıldı.
- **Test edilen akışlar:** Giriş/çıkış ve oturum koruması; katalog sıralama ve ürün detayı; sepete
  ekleme/çıkarma; teslimat formu, tutar hesabı ve sipariş tamamlama. Toplam 7 farklı sayfa test edildi.

## K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|---|---|---|---|---|
| `giris.feature` | 3 (6 koşu) | 2 pozitif, 1 negatif | ✔ (4 örnek) | Geçerli giriş ve 6 ürünlük katalog; kilitli kullanıcı, büyük/küçük harf farklı şifre, boş şifre, boş kullanıcı adı; çıkıştan sonra `inventory.html` adresine doğrudan gidilince erişimin engellenmesi |
| `urun_katalogu.feature` | 2 (5 koşu) | pozitif | ✔ (4 örnek) | Ad A→Z / Z→A ve fiyat artan/azalan sıralamanın gerçekten sıralı listelemesi; katalogda not edilen fiyatın detay sayfasındakiyle aynı olması |
| `sepet.feature` | 4 | pozitif | — | 3 ürün ekleme ve rozet; ürün çıkarma; son ürün çıkınca rozetin kaybolması ve boş sepet; sepete gidip alışverişe dönünce sepetin korunması |
| `odeme.feature` | 3 (5 koşu) | 2 pozitif, 1 negatif | ✔ (3 örnek) | Sipariş tamamlama ve tutar kontrolü (ara toplam = satır fiyatları toplamı, genel toplam = ara toplam + vergi); ad / soyad / posta kodu eksikken devam edilememesi; ödeme iptalinde ürünlerin sepette kalması |
| **Toplam** | **12 senaryo, 20 koşu** | 10 pozitif, 2 negatif senaryo | **3 Outline, 11 örnek** | 94 adım |

## K2.3 Page Object Model Yapısı

Locator'lar yalnızca `pages/` paketinde bulunur. Adım sınıflarında (`stepdefs/`) `By`,
`findElement` veya CSS/XPath ifadesi yoktur; adımlar yalnızca sayfa metotlarını çağırır. Sürücü ve
senaryo verisi, PicoContainer ile senaryo başına oluşturulan `TestBaglami` nesnesiyle adım
sınıfları arasında paylaşılır.

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|---|---|
| `TemelSayfa` | Ortak taban: `WebDriverWait` yardımcıları (görünür, tıklanabilir, adres bekleme), fiyat metnini sayıya çevirme |
| `GirisSayfasi` | Giriş formu (kullanıcı adı, şifre, buton), hata mesajı, korumalı adrese doğrudan gitme |
| `UrunlerSayfasi` | Katalog: ürün kartları, ad/fiyat listeleri, sıralama menüsü, sepete ekle/çıkar, ürün detayına geçiş |
| `UrunDetaySayfasi` | Tek ürün sayfası: ad, fiyat, açıklama, ürünlere dönüş |
| `UstMenu` | Her sayfadaki ortak üst bölüm: sepet simgesi, sepet rozeti, yan menüden çıkış |
| `SepetSayfasi` | Sepet satırları, ödemeye geçiş, alışverişe devam |
| `OdemeBilgiSayfasi` | Teslimat formu (ad, soyad, posta kodu), devam/iptal, form hata mesajı |
| `OdemeOzetSayfasi` | Sipariş özeti: ürün adları, satır fiyatları, ara toplam, vergi, genel toplam, siparişi bitirme |
| `SiparisTamamSayfasi` | Teşekkür mesajı ve ürünlere dönüş |

## K2.4 Bekleme (Wait) Stratejisi

- Örtük bekleme (`implicitlyWait`) sıfıra ayarlandı. Tüm beklemeler `TemelSayfa` içindeki yardımcılarla
  `WebDriverWait` (10 sn) + `ExpectedConditions` kullanılarak açıkça yapılır. Kodda `Thread.sleep` yoktur.
- `visibilityOfElementLocated` / `visibilityOfAllElementsLocatedBy` ile her okuma öncesinde öğenin görünmesi
  beklenir. Tıklamalardan önce `elementToBeClickable` beklenir. Bu sayede kayarak açılan yan menüdeki
  "Logout" bağlantısı da menü tamamen açılınca tıklanır.
- Sayfa geçişleri `urlContains` ile doğrulanır (ör. `checkout-step-two.html`).
- Durum değişimi beklenir: sepete ekledikten sonra butonun "Remove" olması, çıkardıktan sonra yeniden
  "Add to cart" olması beklenir. Sıralama seçildikten sonra etkin seçenek metninin değişmesi
  `textToBe` ile beklenir. Böylece liste yeniden çizilmeden okunmaz.

## K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Çözüm |
|---|---|
| Chrome, demo şifresiyle girişten sonra "parola sızıntısı" uyarı penceresi açıp sayfayı kapatabiliyor | Sürücü fabrikasında parola yöneticisi ve sızıntı kontrolü tercihleri kapatıldı |
| Sepet ve sıralama React ile yeniden çiziliyor; tıklamadan hemen sonra okunan değer eski kalabiliyor | Tıklamadan sonra beklenen durum değişikliği (buton metni, etkin sıralama seçeneği) açıkça bekleniyor |
| Ürün butonlarının `data-test` kimlikleri ürün adından türetiliyor | Kimlik, sayfa sınıfında tek bir metotta (`kimlik()`) üretiliyor; kart bulma ise adın görünen metnine göre XPath ile yapılıyor |
| Sepet rozeti, sepet boşken DOM'dan tamamen kalkıyor | Rozet okuması önce sepet simgesinin görünmesini bekliyor, sonra rozet yoksa 0 dönüyor |
| Senaryoların birbirinin sepetini görme riski (site sepeti tarayıcı deposunda tutuyor) | Her senaryo yeni bir tarayıcı açıp sonunda kapatıyor (`@After`) |
| Başarısız senaryonun nedenini görmek | `@After` kancası ekran görüntüsünü Cucumber raporuna ekliyor ve `target/ekran-goruntuleri/` altına kaydediyor. Kancanın çalıştığı, kasıtlı olarak yanlış beklenti yazılan geçici bir senaryoyla denendi: senaryo kırmızı oldu ("expected: <7> but was: <6>") ve görüntü kaydedildi |

## K2.6 Çalıştırma Sonucu

`mvn test` (Chrome görünür) ve `mvn test -Pheadless` komutlarının ikisi de yerelde başarılı oldu:
**20 senaryo koşusunun 20'si ve 94 adımın 94'ü geçti** (süre yaklaşık 37 sn). Çıktının tamamı Kısım 2
reposunda `docs/mvn-test-ciktisi.txt`, HTML rapor `docs/cucumber-rapor.html` dosyasındadır. Aynı
senaryolar her push'ta GitHub Actions'ta headless Chrome ile çalışır.

```
20 Scenarios (20 passed)
94 Steps (94 passed)
[INFO] Tests run: 20, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

![Kısım 2 Cucumber raporu](img/kisim2-cucumber-rapor.png)
