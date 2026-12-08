# Gereksinimler §3 ve §5.3 (R-3.1 … R-3.8)
Feature: Para Çekme
  Bir müşteri olarak hesabımdan para çekmek istiyorum;
  bakiyemi ve hesap türümün günlük çekim limitini aşan çekimler reddedilmeli.

  Scenario: Bakiyenin bir kısmı çekilir ve kayıt oluşur
    Given "Ali" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    When "Ali" hesabından 300 TL çekilir
    Then işlem başarılı olmalı
    And "Ali" hesabının bakiyesi 700 TL olmalı
    And "Ali" hesabının son işlemi WITHDRAWAL türünde ve SUCCESS durumunda olmalı

  Scenario: Bakiyeden fazla para çekilemez
    Given "Ali" adına STANDARD türünde 500 TL bakiyeli bir hesap açılmış
    When "Ali" hesabından 500.01 TL çekilir
    Then işlem "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli
    And "Ali" hesabının bakiyesi değişmemiş olmalı

  # H-02: bakiyenin tamamı çekilemiyor (R-3.4)
  @hata
  Scenario: Bakiyenin tamamı çekilebilir
    Given "Ali" adına STANDARD türünde 500 TL bakiyeli bir hesap açılmış
    When "Ali" hesabından 500 TL çekilir
    Then işlem başarılı olmalı
    And "Ali" hesabının bakiyesi 0 TL olmalı

  Scenario Outline: Günlük çekim limiti hesap türüne göre uygulanır
    Given "Ali" adına <tur> türünde 30000 TL bakiyeli bir hesap açılmış
    When "Ali" hesabından <ilk_cekim> TL çekilir
    And "Ali" hesabından <ikinci_cekim> TL çekilir
    Then işlem <sonuc>
    And "Ali" hesabının bakiyesi <yeni_bakiye> TL olmalı

    Examples: STANDARD (günlük 5.000 TL)
      | tur      | ilk_cekim | ikinci_cekim | sonuc                                               | yeni_bakiye |
      | STANDARD | 3000      | 2000         | başarılı olmalı                                     | 25000       |
      | STANDARD | 3000      | 2000.01      | "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli | 27000       |
      | STANDARD | 5000      | 0.01         | "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli | 25000       |

    Examples: PREMIUM (günlük 20.000 TL) — limitin altı ve üstü
      | tur     | ilk_cekim | ikinci_cekim | sonuc                                               | yeni_bakiye |
      | PREMIUM | 15000     | 4999.99      | başarılı olmalı                                     | 10000.01    |
      | PREMIUM | 15000     | 5000.01      | "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli | 15000       |

    # H-11: PREMIUM hesapta günlük toplam tam 20.000 TL'ye ulaşan çekim reddediliyor (§3)
    @hata
    Examples: PREMIUM — tam limit
      | tur     | ilk_cekim | ikinci_cekim | sonuc           | yeni_bakiye |
      | PREMIUM | 15000     | 5000         | başarılı olmalı | 10000       |

  Scenario: Transferler günlük çekim limitine sayılmaz
    Given "Ali" adına STANDARD türünde 20000 TL bakiyeli bir hesap açılmış
    And "Veli" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    When "Ali" hesabından "Veli" hesabına 8000 TL transfer edilir
    And "Ali" hesabından 5000 TL çekilir
    Then işlem başarılı olmalı
    And "Ali" hesabının bakiyesi 7000 TL olmalı

  # H-03: dondurulmuş hesaptan para çekilebiliyor (R-3.3)
  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez
    Given "Ali" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    And "Ali" hesabı dondurulmuş
    When "Ali" hesabından 100 TL çekilir
    Then işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    And "Ali" hesabının bakiyesi değişmemiş olmalı

  # H-09: reddedilen denemeler için FAILED kaydı oluşturulmuyor (R-3.8)
  @hata
  Scenario: Reddedilen çekim denemesi işlem geçmişine FAILED olarak yazılır
    Given "Ali" adına STANDARD türünde 100 TL bakiyeli bir hesap açılmış
    When "Ali" hesabından 150 TL çekilir
    Then işlem "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli
    And "Ali" hesabının son işlemi WITHDRAWAL türünde ve FAILED durumunda olmalı
