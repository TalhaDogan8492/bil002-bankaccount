# Gereksinimler §4.2 durum geçiş tablosu ve §5.5–5.7 (R-5.x, R-6.x, R-7.x)
Feature: Hesap Durumu Yönetimi
  Banka yetkilisi olarak hesapları dondurmak, dondurmayı kaldırmak ve kapatmak istiyorum;
  kapalı hesap tekrar açılamamalı, bakiyesi olan hesap kapatılamamalı.

  Scenario Outline: İzin verilen durum geçişleri
    Given "Ayşe" adına STANDARD türünde <bakiye> TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabı <baslangic> durumuna getirilmiş
    When "Ayşe" hesabı için <islem> işlemi yapılır
    Then işlem başarılı olmalı
    And "Ayşe" hesabının durumu <yeni_durum> olmalı
    And "Ayşe" hesabının bakiyesi <bakiye> TL olmalı

    Examples:
      | baslangic | islem    | bakiye | yeni_durum |
      | ACTIVE    | dondurma | 750    | FROZEN     |
      | FROZEN    | çözme    | 750    | ACTIVE     |
      | ACTIVE    | kapatma  | 0      | CLOSED     |
      | FROZEN    | kapatma  | 0      | CLOSED     |

  Scenario Outline: Geçersiz durum geçişleri reddedilir, durum değişmez
    Given "Ayşe" adına STANDARD türünde <bakiye> TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabı <baslangic> durumuna getirilmiş
    When "Ayşe" hesabı için <islem> işlemi yapılır
    Then işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    And "Ayşe" hesabının durumu <baslangic> olmalı

    Examples: Doğru reddedilen geçişler
      | baslangic | islem    | bakiye |
      | ACTIVE    | çözme    | 100    |
      | CLOSED    | dondurma | 0      |
      | CLOSED    | çözme    | 0      |
      | CLOSED    | kapatma  | 0      |

    # H-07: zaten dondurulmuş hesap tekrar dondurulabiliyor (R-5.1)
    @hata
    Examples: Zaten dondurulmuş hesabı dondurma
      | baslangic | islem    | bakiye |
      | FROZEN    | dondurma | 100    |

    # H-06: bakiyesi sıfır olmayan hesap kapatılabiliyor (R-7.2)
    @hata
    Examples: Bakiyesi olan hesabı kapatma
      | baslangic | islem   | bakiye |
      | ACTIVE    | kapatma | 100    |
      | ACTIVE    | kapatma | 0.01   |
      | FROZEN    | kapatma | 100    |

  Scenario: Dondurma ve çözme işlemleri işlem geçmişine yazılmaz
    Given "Ayşe" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    When "Ayşe" hesabı için dondurma işlemi yapılır
    And "Ayşe" hesabı için çözme işlemi yapılır
    And "Ayşe" hesabı için kapatma işlemi yapılır
    Then işlem başarılı olmalı
    And "Ayşe" hesabının işlem geçmişinde 0 kayıt bulunmalı
