# Gereksinimler §5.8 (R-8.1 … R-8.5) — örnek tablosu birebir kullanılmıştır
Feature: Aylık Faiz
  Bir müşteri olarak hesabıma her ay faiz işletilmesini istiyorum;
  faiz kuruşa yuvarlanmalı ve yalnızca aktif hesaplara uygulanmalı.

  Scenario Outline: Aylık faiz hesap türüne göre hesaplanır ve kuruşa yuvarlanır
    Given "Ayşe" adına <tur> türünde <bakiye> TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına aylık faiz uygulanır
    Then işlem başarılı olmalı
    And "Ayşe" hesabının bakiyesi <yeni_bakiye> TL olmalı
    And "Ayşe" hesabının son işlemi INTEREST türünde ve SUCCESS durumunda olmalı

    Examples: Faizi tam lira çıkan örnekler
      | tur      | bakiye | yeni_bakiye |
      | STANDARD | 12000  | 12030       |
      | PREMIUM  | 2400   | 2410        |

    # H-10: faiz tamsayı aritmetiğiyle hesaplandığı için kuruşlar kayboluyor (R-8.3)
    @hata
    Examples: Kuruş içeren örnekler (Gereksinimler §5.8 tablosu)
      | tur      | bakiye  | yeni_bakiye |
      | STANDARD | 1000    | 1002.50     |
      | PREMIUM  | 1000    | 1004.17     |
      | PREMIUM  | 2500.50 | 2510.92     |

  Scenario: Sıfır bakiyeli hesapta faiz sıfırdır
    Given "Ayşe" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına aylık faiz uygulanır
    Then işlem başarılı olmalı
    And "Ayşe" hesabının bakiyesi 0 TL olmalı

  Scenario Outline: Aktif olmayan hesaba faiz uygulanmaz
    Given "Ayşe" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabı <durum>
    When "Ayşe" hesabına aylık faiz uygulanır
    Then işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi değişmemiş olmalı

    Examples:
      | durum       |
      | dondurulmuş |
      | kapatılmış  |
