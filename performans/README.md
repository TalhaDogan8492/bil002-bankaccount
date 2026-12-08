# Performans Testi (JMeter)

Test planı: [`bankaccount-yuk-testi.jmx`](bankaccount-yuk-testi.jmx) (Apache JMeter 5.6.3)

| Thread grubu | Ne yapar | Doğrulama |
|---|---|---|
| 0 - Hazırlık (setUp) | Ortak yatırma hesabı (0 TL) ile transfer hesapları A ve B (10.000'er TL) açılır | 201 |
| 1 - Para yatırma + bakiye sorgulama | 50 kullanıcı, 10 sn rampa, 60 sn. Her kullanıcı kendi hesabını açar, döngüde 10 TL yatırır ve bakiyeyi sorgular (100–300 ms düşünme süresi) | 200 + bakiye = başarılı yatırmaların toplamı |
| 2 - Aynı hesaba eşzamanlı yatırma | 50 kullanıcı × 20 tekrar, Synchronizing Timer ile aynı anda 1 TL | 200; başarılı yanıtlar sayılır |
| 3 - Aynı iki hesap arası eşzamanlı transfer | 50 kullanıcı × 20 tekrar, A→B ve B→A 1'er TL | 200; başarılı yanıtlar yön bazında sayılır |
| 9 - Tutarlılık kontrolü (tearDown) | Son bakiyeleri beklenenle karşılaştırır, A+B toplamının korunduğunu ve hesap numaralarının benzersizliğini (R-1.5) kontrol eder | `tutarlilik.txt` |

## Çalıştırma

```powershell
$env:JMETER_HOME = "C:\yol\apache-jmeter-5.6.3"
.\performans\calistir.ps1                    # yerel: http://localhost:8080 (önce mvn spring-boot:run)
.\performans\calistir.ps1 -Hedef canli       # canlı: https://lab.mykucukkara.com/s/<TOKEN>
```

Canlı serviste token `BIL002_TOKEN` ortam değişkeninden okunur, yoksa gizli olarak sorulur. Token
sonuç dosyalarına yazılmaz (JTL'de URL sütunu kapalı, JMeter logu `%TEMP%` altında) ve çalışma
sonunda sonuç klasörü token için taranır.

Kullanıcı sayısı ve süre değiştirilebilir: `-Kullanici 20 -Sure 30 -EszKullanici 20 -EszTekrar 10`.

## Sonuçlar

`sonuclar/<hedef>/` altında: `sonuclar.jtl` (ham CSV), `rapor/index.html` (HTML pano),
`tutarlilik.txt` (bakiye tutarlılığı), `ozet.md` (örnek bazında istatistik tablosu).
