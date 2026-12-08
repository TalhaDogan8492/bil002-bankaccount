# Gereksinimler §3 ve §5.2 (R-2.1 … R-2.7)
Feature: Para Yatırma
  Bir müşteri olarak hesabıma para yatırmak istiyorum,
  böylece bakiyem artar; hesap türümün tek seferlik limitini aşan yatırmalar reddedilmeli.

  Scenario: Aktif hesaba para yatırılır ve kayıt oluşur
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına 500 TL yatırılır
    Then işlem başarılı olmalı
    And "Ayşe" hesabının bakiyesi 1500 TL olmalı
    And "Ayşe" hesabının son işlemi DEPOSIT türünde ve SUCCESS durumunda olmalı

  Scenario Outline: Tek seferlik yatırma limiti hesap türüne göre uygulanır
    Given "Ayşe" adına <tur> türünde 0 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına <tutar> TL yatırılır
    Then <sonuc>
    And "Ayşe" hesabının bakiyesi <yeni_bakiye> TL olmalı

    Examples: Sınırda ve sınırın hemen altında kabul
      | tur      | tutar    | sonuc                 | yeni_bakiye |
      | STANDARD | 0.01     | işlem başarılı olmalı | 0.01        |
      | STANDARD | 9999.99  | işlem başarılı olmalı | 9999.99     |
      | STANDARD | 10000    | işlem başarılı olmalı | 10000       |
      | PREMIUM  | 50000    | işlem başarılı olmalı | 50000       |

    Examples: Sınırın hemen üstünde ret
      | tur      | tutar    | sonuc                                                    | yeni_bakiye |
      | STANDARD | 10000.01 | işlem "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli | 0           |
      | PREMIUM  | 50000.01 | işlem "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli | 0           |

  Scenario Outline: Sıfır veya negatif tutar yatırılamaz
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına <tutar> TL yatırılır
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi değişmemiş olmalı

    Examples: Negatif tutar
      | tutar |
      | -0.01 |
      | -500  |

    # H-01: 0 TL yatırma kabul ediliyor (R-2.2)
    @hata
    Examples: Sıfır tutar
      | tutar |
      | 0     |

  Scenario Outline: Aktif olmayan hesaba para yatırılamaz
    Given "Ayşe" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabı <durum>
    When "Ayşe" hesabına 100 TL yatırılır
    Then işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi değişmemiş olmalı

    Examples:
      | durum       |
      | dondurulmuş |
      | kapatılmış  |

  Scenario: Olmayan hesaba para yatırılamaz
    Given "Hayalet" adına kayıtlı bir hesap sistemde bulunmuyor
    When "Hayalet" hesabına 100 TL yatırılır
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmeli

  # H-09: reddedilen denemeler için FAILED kaydı oluşturulmuyor (R-2.7)
  @hata
  Scenario: Reddedilen yatırma denemesi işlem geçmişine FAILED olarak yazılır
    Given "Ayşe" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabına 20000 TL yatırılır
    Then işlem "bakiye veya limit yetersiz" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının son işlemi DEPOSIT türünde ve FAILED durumunda olmalı
