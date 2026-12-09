package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.AccountRepository;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * Beyaz kutu testleri: AccountService ve TransactionService içindeki her dal (D = doğru, Y = yanlış)
 * için yazılmıştır. "hata" etiketli testler uygulamadaki bir hatayı yakalar.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double TOLERANS = 0.001;
    private static final String SAHIP = "Beyaz Kutu";

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    // ===================== createAccount =====================

    @Test
    void createAccount_adKosulu_tumDallar() {
        // WB-01 | ownerName == null (D) || isBlank() (D); ikisi de Y ise hesap açılır
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, "STANDARD", 1.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(" ", "STANDARD", 1.0));
        assertEquals(SAHIP, accountService.createAccount("  " + SAHIP + " ", "STANDARD", 1.0).getOwnerName());
    }

    @Test
    void createAccount_turKosulu_tumDallar() {
        // WB-02 | !STANDARD && !PREMIUM: STANDARD (Y), PREMIUM (D,Y), diğer (D,D)
        assertEquals("STANDARD", accountService.createAccount(SAHIP, "STANDARD", 1.0).getAccountType());
        assertEquals("PREMIUM", accountService.createAccount(SAHIP, "PREMIUM", 1.0).getAccountType());
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(SAHIP, "VIP", 1.0));
    }

    @Test
    void createAccount_bakiyeTernary_ikiDal() {
        // WB-03 | initialBalance != null ? initialBalance : 0.0
        assertEquals(75.5, bakiye(hesapAc("STANDARD", 75.5)), TOLERANS);
        assertEquals(0.0, bakiye(hesapAc("STANDARD", null)), TOLERANS);
    }

    @Tag("hata")
    @Test
    void createAccount_numaraCakisirsa_yeniNumaraUretmeli() {
        // WB-04 | R-1.5: generateAccountNumber() üretilen numaranın kullanımda olup olmadığına bakmıyor | Rapor: H-12
        // Rastgele üreteç sırayla 42, 42, 43 verir: ikinci hesapta çakışma oluşur.
        AccountService servis = new AccountService(accountRepository, transactionService);
        ReflectionTestUtils.setField(servis, "random", new SiraliRandom(42L, 42L, 43L));
        String birinci = servis.createAccount(SAHIP, "STANDARD", 0.0).getAccountNumber();
        String ikinci = servis.createAccount(SAHIP, "STANDARD", 0.0).getAccountNumber();
        assertNotEquals(birinci, ikinci);
    }

    // ===================== getAccount / findAccount / getAllAccounts =====================

    @Test
    void hesapSorgulama_bulunanVeBulunmayan() {
        // WB-05 | orElseThrow'un iki yolu
        String no = hesapAc("STANDARD", 10.0);
        assertEquals(no, accountService.getAccount(no).getAccountNumber());
        assertTrue(accountService.findAccount(no).isPresent());
        assertTrue(accountService.findAccount("0000000000").isEmpty());
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount("0000000000"));
        assertTrue(accountService.getAllAccounts().stream().anyMatch(h -> no.equals(h.getAccountNumber())));
    }

    // ===================== deposit =====================

    @Test
    void deposit_tutarKosulu_nullVeNegatif() {
        // WB-06 | amount == null (D) || amount < 0 (D)
        String no = hesapAc("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, null));
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, -0.01));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    @Test
    void deposit_requireActive_ikiDal() {
        // WB-07 | status != ACTIVE: önce D (dondurulmuş), sonra Y (çözülmüş)
        String no = hesapAc("STANDARD", 100.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 10.0));
        accountService.unfreezeAccount(no);
        accountService.deposit(no, 10.0);
        assertEquals(110.0, bakiye(no), TOLERANS);
    }

    @Test
    void deposit_limitTernary_turuneGoreDegisir() {
        // WB-08 | checkDepositLimit: 20.000 TL STANDARD'da limit üstü (D), PREMIUM'da limit altı (Y)
        String standart = hesapAc("STANDARD", 0.0);
        String premium = hesapAc("PREMIUM", 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(standart, 20000.0));
        accountService.deposit(premium, 20000.0);
        assertEquals(0.0, bakiye(standart), TOLERANS);
        assertEquals(20000.0, bakiye(premium), TOLERANS);
    }

    // ===================== withdraw =====================

    @Test
    void withdraw_tutarKosulu_nullVeSifir() {
        // WB-09 | amount == null (D) || amount <= 0 (D)
        String no = hesapAc("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, null));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, 0.0));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    @Test
    void withdraw_yeterliBakiyeKosulu_ikiDal() {
        // WB-10 | ensureSufficientBalance: yetersiz (D), yeterli (Y)
        String no = hesapAc("STANDARD", 100.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(no, 150.0));
        accountService.withdraw(no, 40.0);
        assertEquals(60.0, bakiye(no), TOLERANS);
    }

    @Test
    void withdraw_gunlukLimitKontrol_standart() {
        // WB-11 | checkDailyWithdrawalLimit, else if dalı: total > 5.000 önce Y, sonra D
        String no = hesapAc("STANDARD", 9000.0);
        accountService.withdraw(no, 4500.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 600.0));
        assertEquals(4500.0, bakiye(no), TOLERANS);
    }

    @Test
    void withdraw_gunlukLimitKontrol_premium() {
        // WB-12 | checkDailyWithdrawalLimit, PREMIUM dalı: önce Y, sonra D
        String no = hesapAc("PREMIUM", 40000.0);
        accountService.withdraw(no, 15000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 6000.0));
        assertEquals(25000.0, bakiye(no), TOLERANS);
    }

    @Tag("hata")
    @Test
    void withdraw_dunkuCekim_bugunkuLimiteSayilmamali() {
        // WB-13 | Bölüm 3, G-6: getDailyWithdrawalTotal() tarihe göre filtrelemiyor | Rapor: H-13
        // Bir gün beklemek yerine veritabanına dünün tarihiyle bir çekim kaydı eklenir.
        String no = hesapAc("STANDARD", 10000.0);
        kayitEkle(no, TransactionType.WITHDRAWAL, 5000.0, TransactionStatus.SUCCESS, LocalDateTime.now().minusDays(1));
        assertDoesNotThrow(() -> accountService.withdraw(no, 1000.0));
        assertEquals(9000.0, bakiye(no), TOLERANS);
    }

    // ===================== transfer =====================

    @Test
    void transfer_tutarKosulu_nullVeNegatif() {
        // WB-14 | amount == null (D) || amount <= 0 (D)
        String kaynak = hesapAc("STANDARD", 100.0);
        String hedef = hesapAc("STANDARD", 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(kaynak, hedef, null));
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(kaynak, hedef, -5.0));
        assertEquals(100.0, bakiye(kaynak), TOLERANS);
    }

    @Test
    void transfer_kaynakDurumuVeBakiye_tumDallar() {
        // WB-15 | validateTransferParties (D/Y) ve source.getBalance() < amount (D/Y)
        String kaynak = hesapAc("STANDARD", 100.0);
        String hedef = hesapAc("STANDARD", 0.0);
        accountService.freezeAccount(kaynak);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 50.0));
        accountService.unfreezeAccount(kaynak);
        assertThrows(InsufficientBalanceException.class, () -> accountService.transfer(kaynak, hedef, 101.0));
        accountService.transfer(kaynak, hedef, 60.0);
        assertEquals(40.0, bakiye(kaynak), TOLERANS);
        assertEquals(60.0, bakiye(hedef), TOLERANS);
    }

    // ===================== freeze / unfreeze / close =====================

    @Test
    void durumMetotlari_herKosulunIkiDali() {
        // WB-16 | freeze: CLOSED mı, unfreeze: FROZEN değil mi, close: CLOSED mı
        String no = hesapAc("STANDARD", 0.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        assertEquals(AccountStatus.FROZEN, accountService.freezeAccount(no).getStatus());
        assertEquals(AccountStatus.ACTIVE, accountService.unfreezeAccount(no).getStatus());
        assertEquals(AccountStatus.CLOSED, accountService.closeAccount(no).getStatus());
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
    }

    // ===================== calculateInterest =====================

    @Test
    void calculateInterest_standartHesap_dogruFaiz() {
        // WB-17 | oran ternary'si, STANDARD dalı: 1.200 x 0,03 / 12 = 3,00
        String no = hesapAc("STANDARD", 1200.0);
        accountService.calculateInterest(no);
        assertEquals(1203.0, bakiye(no), TOLERANS);
    }

    @Test
    void calculateInterest_premiumHesap_dogruFaiz() {
        // WB-18 | oran ternary'si, PREMIUM dalı: 1.200 x 0,05 / 12 = 5,00
        String no = hesapAc("PREMIUM", 1200.0);
        accountService.calculateInterest(no);
        assertEquals(1205.0, bakiye(no), TOLERANS);
    }

    @Tag("hata")
    @Test
    void calculateInterest_tamsayiBolmesi_faiziSifirlamamali() {
        // WB-19 | R-8.3: longValue() ve tamsayı bölmesi; 399 x 0,03 / 12 = 1,00 yerine 0 | Rapor: H-05
        String no = hesapAc("STANDARD", 399.0);
        accountService.calculateInterest(no);
        assertEquals(400.0, bakiye(no), TOLERANS);
    }

    // ===================== TransactionService =====================

    @Test
    void gunlukToplam_yalnizcaBasariliCekimleriSayar() {
        // WB-20 | Bölüm 3: FAILED çekim ve TRANSFER toplama girmez
        String no = hesapAc("STANDARD", 1000.0);
        LocalDateTime simdi = LocalDateTime.now();
        kayitEkle(no, TransactionType.WITHDRAWAL, 100.0, TransactionStatus.SUCCESS, simdi);
        kayitEkle(no, TransactionType.WITHDRAWAL, 200.0, TransactionStatus.FAILED, simdi);
        kayitEkle(no, TransactionType.TRANSFER, 400.0, TransactionStatus.SUCCESS, simdi);
        assertEquals(100.0, transactionService.getDailyWithdrawalTotal(no), TOLERANS);
    }

    @Test
    void islemGecmisi_yenidenEskiyeSirali() {
        // WB-21 | R-9.3, R-9.4
        String no = hesapAc("STANDARD", 1000.0);
        assertTrue(accountService.getTransactionHistory(no).isEmpty());
        accountService.deposit(no, 50.0);
        accountService.withdraw(no, 20.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(no);
        assertEquals(2, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(1030.0, gecmis.get(0).getBalanceAfter(), TOLERANS);
        assertEquals(TransactionType.DEPOSIT, gecmis.get(1).getType());
    }

    // ===================== Yardımcılar =====================

    private String hesapAc(String tur, Double bakiye) {
        return accountService.createAccount(SAHIP, tur, bakiye).getAccountNumber();
    }

    private double bakiye(String no) {
        return accountService.getAccount(no).getBalance();
    }

    private void kayitEkle(String no, TransactionType tip, double tutar, TransactionStatus sonuc,
                           LocalDateTime zaman) {
        Transaction kayit = new Transaction(no, tip, tutar, bakiye(no), "Test verisi", sonuc);
        kayit.setTimestamp(zaman);
        transactionRepository.save(kayit);
    }

    /** Verilen değerleri sırayla döndüren, test için kontrol edilebilir rastgele üreteç. */
    private static class SiraliRandom extends Random {

        private static final long serialVersionUID = 1L;

        private final long[] degerler;
        private int sira;

        SiraliRandom(long... degerler) {
            this.degerler = degerler;
        }

        @Override
        public long nextLong(long ustSinir) {
            return degerler[sira++];
        }
    }
}
