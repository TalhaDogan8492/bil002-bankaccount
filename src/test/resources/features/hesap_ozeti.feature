# TDD ile eklenen özellik: GET /api/accounts/{no}/summary
Feature: Hesap Özeti
  Bir müşteri olarak hesabımın özetini görmek istiyorum:
  toplam yatırdığım, toplam çektiğim tutar ve işlem sayım.

  Scenario: Yatırma ve çekme işlemleri özete yansır
    Given "Ayşe" adına STANDARD türünde 1000 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabına 1000 TL yatırılır
    And "Ayşe" hesabına 500 TL yatırılır
    And "Ayşe" hesabından 200 TL çekilir
    When "Ayşe" hesabının özeti sorgulanır
    Then işlem başarılı olmalı
    And özette toplam yatırılan 1500 TL, toplam çekilen 200 TL ve işlem sayısı 3 olmalı

  Scenario: Transfer toplamlara girmez, işlem sayısına girer
    Given "Ayşe" adına STANDARD türünde 5000 TL bakiyeli bir hesap açılmış
    And "Mehmet" adına STANDARD türünde 0 TL bakiyeli bir hesap açılmış
    And "Ayşe" hesabından "Mehmet" hesabına 2000 TL transfer edilir
    When "Mehmet" hesabının özeti sorgulanır
    Then özette toplam yatırılan 0 TL, toplam çekilen 0 TL ve işlem sayısı 1 olmalı

  Scenario: Olmayan hesabın özeti sorgulanamaz
    Given "Hayalet" adına kayıtlı bir hesap sistemde bulunmuyor
    When "Hayalet" hesabının özeti sorgulanır
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmeli
