Feature: Hesap durumu
  Banka hesabı dondurabilmeli, çözebilmeli ve yalnızca boş hesabı kapatabilmeli

  Scenario: Dondurulan hesap çözülebilir
    Given bakiyesi 400 TL olan STANDARD bir hesap var
    And hesap daha önce dondurulmuş
    When hesabın dondurulması kaldırılır
    Then işlem başarılı olmalı
    And hesabın durumu "aktif" olmalı
    And hesabın bakiyesi 400 TL olmalı

  Scenario: Boş hesap kapatılabilir
    Given bakiyesi 0 TL olan STANDARD bir hesap var
    When hesap kapatılır
    Then işlem başarılı olmalı
    And hesabın durumu "kapalı" olmalı

  # R-7.2, Rapor: H-08
  @hata
  Scenario: Parası olan hesap kapatılamaz
    Given bakiyesi 400 TL olan STANDARD bir hesap var
    When hesap kapatılır
    Then işlem "hesap durumu" nedeniyle reddedilmeli
    And hesabın durumu "aktif" olmalı

  Scenario: Kapalı hesap tekrar açılamaz
    Given bakiyesi 0 TL olan STANDARD bir hesap var
    And hesap daha önce kapatılmış
    When hesabın dondurulması kaldırılır
    Then işlem "hesap durumu" nedeniyle reddedilmeli
    And hesabın durumu "kapalı" olmalı
