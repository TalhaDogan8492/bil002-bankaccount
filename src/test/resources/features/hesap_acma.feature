# Gereksinimler §5.1 (R-1.1 … R-1.7)
Feature: Hesap Açma
  Bir müşteri olarak STANDARD veya PREMIUM türünde banka hesabı açmak istiyorum,
  böylece para yatırıp çekebilirim.

  Scenario Outline: Geçerli bilgilerle hesap açılır
    When "<ad>" adına "<tur>" türünde, başlangıç bakiyesi "<bakiye>" olan bir hesap açılmak istenir
    Then işlem başarılı olmalı
    And açılan hesap AKTİF durumda ve geçerli bir hesap numarasıyla oluşturulmuş olmalı
    And açılan hesabın bakiyesi <beklenen> TL olmalı
    And açılan hesap için işlem kaydı oluşturulmamış olmalı

    Examples:
      | ad          | tur      | bakiye        | beklenen |
      | Ayşe Yılmaz | STANDARD | 1000          | 1000     |
      | Mehmet Kaya | PREMIUM  | 0             | 0        |
      | Zeynep Ak   | STANDARD | belirtilmemiş | 0        |

  Scenario Outline: Eksik veya hatalı bilgiyle hesap açılamaz
    When "<ad>" adına "<tur>" türünde, başlangıç bakiyesi "<bakiye>" olan bir hesap açılmak istenir
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli

    Examples: Hesap sahibinin adı
      | ad            | tur      | bakiye |
      |               | STANDARD | 100    |
      | belirtilmemiş | PREMIUM  | 100    |

    Examples: Hesap türü
      | ad  | tur           | bakiye |
      | Ali | GOLD          | 100    |
      | Ali | standard      | 100    |
      | Ali | belirtilmemiş | 100    |

  Scenario: Yalnızca boşluklardan oluşan adla hesap açılamaz
    When "   " adına "STANDARD" türünde, başlangıç bakiyesi "100" olan bir hesap açılmak istenir
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli

  # H-08: negatif başlangıç bakiyesi kabul ediliyor (R-1.4)
  @hata
  Scenario: Negatif başlangıç bakiyesiyle hesap açılamaz
    When "Ali" adına "STANDARD" türünde, başlangıç bakiyesi "-0.01" olan bir hesap açılmak istenir
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
