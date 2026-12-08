# Gereksinimler §5.4 (R-4.1 … R-4.8), G-4, G-5
Feature: Hesaplar Arası Transfer
  Bir müşteri olarak hesabımdan başka bir hesaba para göndermek istiyorum;
  transfer ya tamamen gerçekleşmeli ya da hiç gerçekleşmemeli.

  Background:
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    And "Mehmet" adına PREMIUM türünde 200 TL bakiyeli bir hesap açılmış

  Scenario: İki aktif hesap arasında transfer yapılır
    When "Ayşe" hesabından "Mehmet" hesabına 300 TL transfer edilir
    Then işlem başarılı olmalı
    And "Ayşe" hesabının bakiyesi 700 TL olmalı
    And "Mehmet" hesabının bakiyesi 500 TL olmalı
    And "Ayşe" hesabının son işlemi TRANSFER türünde ve SUCCESS durumunda olmalı
    And "Mehmet" hesabının son işlemi TRANSFER türünde ve SUCCESS durumunda olmalı

  Scenario: Bakiyenin tamamı transfer edilebilir
    When "Ayşe" hesabından "Mehmet" hesabına 1000 TL transfer edilir
    Then işlem başarılı olmalı
    And "Ayşe" hesabının bakiyesi 0 TL olmalı
    And "Mehmet" hesabının bakiyesi 1200 TL olmalı

  Scenario Outline: Kurallara aykırı transfer reddedilir ve iki bakiye de değişmez
    When "Ayşe" hesabından "Mehmet" hesabına <tutar> TL transfer edilir
    Then işlem "<gerekce>" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi değişmemiş olmalı
    And "Mehmet" hesabının bakiyesi değişmemiş olmalı

    Examples:
      | tutar   | gerekce                    |
      | 0       | geçersiz girdi             |
      | -100    | geçersiz girdi             |
      | 1000.01 | bakiye veya limit yetersiz |

  Scenario Outline: Aktif olmayan hesapla transfer yapılamaz
    Given "<hesap>" hesabı <durum>
    When "Ayşe" hesabından "Mehmet" hesabına 100 TL transfer edilir
    Then işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi değişmemiş olmalı
    And "Mehmet" hesabının bakiyesi değişmemiş olmalı

    Examples: Gönderen hesap aktif değil
      | hesap | durum       |
      | Ayşe  | dondurulmuş |

    # H-05: alıcı hesabın durumu kontrol edilmiyor (R-4.3)
    @hata
    Examples: Alıcı hesap aktif değil
      | hesap  | durum       |
      | Mehmet | dondurulmuş |

  # H-04: bir hesaptan aynı hesaba transfer kabul ediliyor (R-4.4)
  @hata
  Scenario: Aynı hesaba transfer yapılamaz
    When "Ayşe" hesabından "Ayşe" hesabına 100 TL transfer edilir
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının işlem geçmişinde 0 kayıt bulunmalı

  Scenario: Alıcı hesap bulunamazsa gönderenden para düşülmez
    Given "Hayalet" adına kayıtlı bir hesap sistemde bulunmuyor
    When "Ayşe" hesabından "Hayalet" hesabına 100 TL transfer edilir
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının bakiyesi değişmemiş olmalı
