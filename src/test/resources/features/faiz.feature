Feature: Aylık faiz
  Aylık faiz = bakiye x yıllık oran / 12 (STANDARD %3, PREMIUM %5)

  Scenario Outline: Faiz hesap türüne göre hesaplanır
    Given bakiyesi <bakiye> TL olan <tur> bir hesap var
    When hesaba aylık faiz uygulanır
    Then işlem başarılı olmalı
    And hesabın bakiyesi <yeni> TL olmalı

    Examples:
      | tur      | bakiye | yeni |
      | STANDARD | 1200   | 1203 |
      | PREMIUM  | 1200   | 1205 |
      | STANDARD | 0      | 0    |

  # R-8.3, Rapor: H-05
  @hata
  Scenario Outline: Faizin kuruşları kaybolmamalı
    Given bakiyesi 1000 TL olan <tur> bir hesap var
    When hesaba aylık faiz uygulanır
    Then hesabın bakiyesi <yeni> TL olmalı

    Examples:
      | tur      | yeni    |
      | STANDARD | 1002.50 |
      | PREMIUM  | 1004.17 |

  Scenario: Dondurulmuş hesaba faiz uygulanmaz
    Given bakiyesi 1200 TL olan STANDARD bir hesap var
    And hesap daha önce dondurulmuş
    When hesaba aylık faiz uygulanır
    Then işlem "hesap durumu" nedeniyle reddedilmeli
    And hesabın bakiyesi 1200 TL olmalı
