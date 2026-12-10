Feature: Hesaplar arası transfer
  Müşteri başka bir aktif hesaba para gönderebilmeli, hatalı transferlerde para yer değiştirmemeli

  Background:
    Given bakiyesi 1000 TL olan STANDARD bir hesap var
    And bakiyesi 200 TL olan bir alıcı hesap var

  Scenario: İki aktif hesap arasında transfer yapılır
    When alıcı hesaba 250 TL gönderilir
    Then işlem başarılı olmalı
    And hesabın bakiyesi 750 TL olmalı
    And alıcı hesabın bakiyesi 450 TL olmalı

  Scenario: Yetersiz bakiyeyle transfer yapılamaz
    When alıcı hesaba 1000.01 TL gönderilir
    Then işlem "yetersiz bakiye" nedeniyle reddedilmeli
    And hesabın bakiyesi 1000 TL olmalı
    And alıcı hesabın bakiyesi 200 TL olmalı

  # R-4.3, Rapor: H-10
  @hata
  Scenario: Dondurulmuş hesaba para gönderilemez
    Given alıcı hesap daha önce dondurulmuş
    When alıcı hesaba 250 TL gönderilir
    Then işlem "hesap durumu" nedeniyle reddedilmeli
    And hesabın bakiyesi 1000 TL olmalı
    And alıcı hesabın bakiyesi 200 TL olmalı

  # R-4.4, Rapor: H-11
  @hata
  Scenario: Müşteri aynı hesaba transfer yapamaz
    When hesabın kendisine 250 TL gönderilir
    Then işlem "geçersiz istek" nedeniyle reddedilmeli
    And hesabın bakiyesi 1000 TL olmalı
