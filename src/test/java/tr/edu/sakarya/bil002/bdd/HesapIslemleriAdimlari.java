package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Hesap açma, para çekme, transfer, hesap durumu ve faiz senaryolarının adımları.
 * When adımları hatayı saklar; işlemin başarılı mı reddedilmiş mi olduğuna Then adımları karar verir.
 */
public class HesapIslemleriAdimlari {

    private static final double TOLERANS = 0.001;

    /** Senaryodaki ret nedeni ile servisin fırlatması gereken istisna. */
    private static final Map<String, Class<? extends Exception>> RET_NEDENLERI = Map.of(
            "yetersiz bakiye", InsufficientBalanceException.class,
            "hesap durumu", InvalidAccountStateException.class,
            "geçersiz istek", IllegalArgumentException.class);

    private static final Map<String, AccountStatus> DURUMLAR = Map.of(
            "aktif", AccountStatus.ACTIVE,
            "dondurulmuş", AccountStatus.FROZEN,
            "kapalı", AccountStatus.CLOSED);

    @Autowired
    private AccountService accountService;

    private String hesapNo;
    private String aliciNo;
    private Exception hata;

    // ===================== Given: başlangıç durumu =====================

    @Given("bakiyesi {double} TL olan {word} bir hesap var")
    public void hesapVar(double bakiye, String tur) {
        hesapNo = accountService.createAccount("BDD Müşterisi", tur, bakiye).getAccountNumber();
    }

    @Given("bakiyesi {double} TL olan bir alıcı hesap var")
    public void aliciHesapVar(double bakiye) {
        aliciNo = accountService.createAccount("BDD Alıcısı", "STANDARD", bakiye).getAccountNumber();
    }

    @Given("hesap daha önce dondurulmuş")
    public void hesapDondurulmus() {
        accountService.freezeAccount(hesapNo);
    }

    @Given("alıcı hesap daha önce dondurulmuş")
    public void aliciHesapDondurulmus() {
        accountService.freezeAccount(aliciNo);
    }

    @Given("hesap daha önce kapatılmış")
    public void hesapKapatilmis() {
        accountService.closeAccount(hesapNo);
    }

    // ===================== When: yapılan işlem =====================

    @When("hesaptan {double} TL çekilir")
    public void paraCekilir(double tutar) {
        dene(() -> accountService.withdraw(hesapNo, tutar));
    }

    @When("alıcı hesaba {double} TL gönderilir")
    public void aliciyaGonderilir(double tutar) {
        dene(() -> accountService.transfer(hesapNo, aliciNo, tutar));
    }

    @When("hesabın kendisine {double} TL gönderilir")
    public void kendisineGonderilir(double tutar) {
        dene(() -> accountService.transfer(hesapNo, hesapNo, tutar));
    }

    @When("hesabın dondurulması kaldırılır")
    public void dondurmaKaldirilir() {
        dene(() -> accountService.unfreezeAccount(hesapNo));
    }

    @When("hesap kapatılır")
    public void hesapKapatilir() {
        dene(() -> accountService.closeAccount(hesapNo));
    }

    @When("{string} adına {double} TL ile {string} türünde hesap açılır")
    public void hesapAcilir(String ad, double bakiye, String tur) {
        dene(() -> hesapNo = accountService.createAccount(ad, tur, bakiye).getAccountNumber());
    }

    @When("hesaba aylık faiz uygulanır")
    public void faizUygulanir() {
        dene(() -> accountService.calculateInterest(hesapNo));
    }

    // ===================== Then: beklenen sonuç =====================

    @Then("işlem başarılı olmalı")
    public void islemBasariliOlmali() {
        assertNull(hata, "İşlemin başarılı olması bekleniyordu ama reddedildi: " + hata);
    }

    @Then("işlem {string} nedeniyle reddedilmeli")
    public void islemNedeniyleReddedilmeli(String neden) {
        assertNotNull(RET_NEDENLERI.get(neden), "Tanımsız ret nedeni: " + neden);
        assertNotNull(hata, "İşlemin reddedilmesi bekleniyordu ama başarılı oldu");
        assertEquals(RET_NEDENLERI.get(neden), hata.getClass());
    }

    @Then("hesabın bakiyesi {double} TL olmalı")
    public void hesabinBakiyesi(double beklenen) {
        assertEquals(beklenen, accountService.getAccount(hesapNo).getBalance(), TOLERANS);
    }

    @Then("alıcı hesabın bakiyesi {double} TL olmalı")
    public void aliciHesabinBakiyesi(double beklenen) {
        assertEquals(beklenen, accountService.getAccount(aliciNo).getBalance(), TOLERANS);
    }

    @Then("hesabın durumu {string} olmalı")
    public void hesabinDurumu(String beklenen) {
        assertEquals(DURUMLAR.get(beklenen), accountService.getAccount(hesapNo).getStatus());
    }

    private void dene(Runnable islem) {
        try {
            islem.run();
        } catch (RuntimeException e) {
            hata = e;
        }
    }
}
