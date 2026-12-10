Feature: Para çekme
  Müşteri, bakiyesi yettiği ve hesabı aktif olduğu sürece hesabından para çekebilmeli

  Scenario Outline: Normal tutar çekilir
    Given bakiyesi <bakiye> TL olan <tur> bir hesap var
    When hesaptan <tutar> TL çekilir
    Then işlem başarılı olmalı
    And hesabın bakiyesi <kalan> TL olmalı

    Examples:
      | tur      | bakiye | tutar | kalan |
      | STANDARD | 1000   | 300   | 700   |
      | PREMIUM  | 20000  | 7500  | 12500 |

  # R-3.4, Rapor: H-06
  @hata
  Scenario: Bakiyenin tamamı çekilebilmeli
    Given bakiyesi 500 TL olan STANDARD bir hesap var
    When hesaptan 500 TL çekilir
    Then işlem başarılı olmalı
    And hesabın bakiyesi 0 TL olmalı

  Scenario Outline: Bakiyeden fazlası çekilemez
    Given bakiyesi 500 TL olan STANDARD bir hesap var
    When hesaptan <tutar> TL çekilir
    Then işlem "yetersiz bakiye" nedeniyle reddedilmeli
    And hesabın bakiyesi 500 TL olmalı

    Examples:
      | tutar  |
      | 500.01 |
      | 900    |

  # R-3.3, Rapor: H-03
  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez
    Given bakiyesi 500 TL olan STANDARD bir hesap var
    And hesap daha önce dondurulmuş
    When hesaptan 100 TL çekilir
    Then işlem "hesap durumu" nedeniyle reddedilmeli
    And hesabın bakiyesi 500 TL olmalı
