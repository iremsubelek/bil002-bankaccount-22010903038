Feature: Hesap açma
  Banka yalnızca geçerli bilgilerle hesap açmalı

  Scenario Outline: Geçerli bilgilerle hesap açılır
    When "Ayşe Yılmaz" adına <bakiye> TL ile "<tur>" türünde hesap açılır
    Then işlem başarılı olmalı
    And hesabın durumu "aktif" olmalı
    And hesabın bakiyesi <bakiye> TL olmalı

    Examples: 0 TL ile de hesap açılabilir (R-1.4)
      | tur      | bakiye |
      | STANDARD | 1000   |
      | PREMIUM  | 0      |

  Scenario Outline: Bankada olmayan hesap türü seçilemez
    When "Ayşe Yılmaz" adına 1000 TL ile "<tur>" türünde hesap açılır
    Then işlem "geçersiz istek" nedeniyle reddedilmeli

    Examples: Yalnızca STANDARD ve PREMIUM vardır (R-1.2)
      | tur      |
      | EURO     |
      | GOLD     |
      | standard |

  Scenario: Ad boş bırakılamaz
    When "" adına 1000 TL ile "STANDARD" türünde hesap açılır
    Then işlem "geçersiz istek" nedeniyle reddedilmeli

  # R-1.4, Rapor: H-02
  @hata
  Scenario: Eksi bakiyeyle hesap açılamaz
    When "Ayşe Yılmaz" adına -100 TL ile "STANDARD" türünde hesap açılır
    Then işlem "geçersiz istek" nedeniyle reddedilmeli
