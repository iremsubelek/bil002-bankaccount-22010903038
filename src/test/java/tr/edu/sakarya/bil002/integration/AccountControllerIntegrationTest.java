package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/**
 * Entegrasyon testleri: HTTP isteğinden veritabanına kadar tüm akış MockMvc ile denenir.
 * Her endpoint için en az bir başarılı ve bir hatalı istek vardır (docs/API.md, GEREKSINIMLER.md Bölüm 7).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    private static final String OLMAYAN_HESAP = "0000000000";
    private static final String TRANSFER = "/api/transactions/transfer";

    @Autowired
    private MockMvc mockMvc;

    // ===================== POST /api/accounts =====================

    @Test
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        // API-01 | R-1.5, R-1.6
        gonder("/api/accounts", hesapJson("STANDARD", 1000.0))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber", matchesPattern("[1-9][0-9]{9}")))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void createAccount_gecersizTur_400Donmeli() throws Exception {
        // API-02 | R-1.2
        hataBekle(gonder("/api/accounts", hesapJson("GOLD", 1000.0)), 400);
    }

    @Test
    void createAccount_bozukJson_400Donmeli() throws Exception {
        // API-03 | Bölüm 7
        hataBekle(gonder("/api/accounts", "{ bozuk"), 400);
    }

    @Tag("hata")
    @Test
    void createAccount_negatifBakiye_400Donmeli() throws Exception {
        // API-04 | R-1.4 | Rapor: H-02
        hataBekle(gonder("/api/accounts", hesapJson("STANDARD", -1.0)), 400);
    }

    // ===================== GET /api/accounts =====================

    @Test
    void getAllAccounts_acilanHesabiListeler() throws Exception {
        // API-05 | API Referansı
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].accountNumber", hasItem(no)));
    }

    @Test
    void getAllAccounts_desteklenmeyenMetot_405Donmeli() throws Exception {
        // API-06 | API'de DELETE tanımlı değil
        mockMvc.perform(delete("/api/accounts")).andExpect(status().isMethodNotAllowed());
    }

    // ===================== GET /api/accounts/{no} =====================

    @Test
    void getAccount_mevcutHesap_200Donmeli() throws Exception {
        // API-07 | R-10.1
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(get("/api/accounts/" + no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.accountType").value("STANDARD"));
    }

    @Tag("hata")
    @Test
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        // API-08 | R-10.2: uygulama 200 ve boş gövde dönüyor | Rapor: H-14
        mockMvc.perform(get("/api/accounts/" + OLMAYAN_HESAP)).andExpect(status().isNotFound());
    }

    // ===================== POST /api/accounts/{no}/deposit =====================

    @Test
    void deposit_aktifHesap_200Donmeli() throws Exception {
        // API-09 | R-2.5
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/deposit", tutar(500.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    @Test
    void deposit_eksikTutar_400Donmeli() throws Exception {
        // API-10 | Bölüm 7
        String no = hesapAc("STANDARD", 1000.0);
        hataBekle(gonder("/api/accounts/" + no + "/deposit", "{}"), 400);
        bakiyeBekle(no, 1000.0);
    }

    @Tag("hata")
    @Test
    void deposit_sifirTutar_400Donmeli() throws Exception {
        // API-11 | R-2.2 | Rapor: H-01
        String no = hesapAc("STANDARD", 1000.0);
        hataBekle(gonder("/api/accounts/" + no + "/deposit", tutar(0.0)), 400);
    }

    @Test
    void deposit_olmayanHesap_404Donmeli() throws Exception {
        // API-12 | R-2.1
        String no = OLMAYAN_HESAP;
        hataBekle(gonder("/api/accounts/" + no + "/deposit", tutar(10.0)), 404);
    }

    @Test
    void deposit_dondurulmusHesap_409Donmeli() throws Exception {
        // API-13 | R-2.3
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/freeze", null);
        hataBekle(gonder("/api/accounts/" + no + "/deposit", tutar(10.0)), 409);
        bakiyeBekle(no, 1000.0);
    }

    @Test
    void deposit_limitUstu_422Donmeli() throws Exception {
        // API-14 | R-2.4
        String no = hesapAc("STANDARD", 1000.0);
        hataBekle(gonder("/api/accounts/" + no + "/deposit", tutar(10000.01)), 422);
        bakiyeBekle(no, 1000.0);
    }

    // ===================== POST /api/accounts/{no}/withdraw =====================

    @Test
    void withdraw_gecerliTutar_200Donmeli() throws Exception {
        // API-15 | R-3.6
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/withdraw", tutar(200.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    @Test
    void withdraw_negatifTutar_400Donmeli() throws Exception {
        // API-16 | R-3.2
        String no = hesapAc("STANDARD", 1000.0);
        hataBekle(gonder("/api/accounts/" + no + "/withdraw", tutar(-5.0)), 400);
    }

    @Test
    void withdraw_olmayanHesap_404Donmeli() throws Exception {
        // API-17 | R-3.1
        String no = OLMAYAN_HESAP;
        hataBekle(gonder("/api/accounts/" + no + "/withdraw", tutar(10.0)), 404);
    }

    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_409Donmeli() throws Exception {
        // API-18 | R-3.3 | Rapor: H-03
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/freeze", null);
        hataBekle(gonder("/api/accounts/" + no + "/withdraw", tutar(10.0)), 409);
    }

    @Test
    void withdraw_yetersizBakiye_422Donmeli() throws Exception {
        // API-19 | R-3.4
        String no = hesapAc("STANDARD", 1000.0);
        hataBekle(gonder("/api/accounts/" + no + "/withdraw", tutar(1000.01)), 422);
        bakiyeBekle(no, 1000.0);
    }

    @Test
    void withdraw_gunlukLimitUstu_422Donmeli() throws Exception {
        // API-20 | R-3.5
        String no = hesapAc("STANDARD", 9000.0);
        hataBekle(gonder("/api/accounts/" + no + "/withdraw", tutar(5000.01)), 422);
        bakiyeBekle(no, 9000.0);
    }

    // ===================== POST freeze / unfreeze / close =====================

    @Test
    void freeze_aktifHesap_200Donmeli() throws Exception {
        // API-21 | R-5.2
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/freeze", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"))
                .andExpect(jsonPath("$.balance").value(1000.0));
    }

    @Test
    void freeze_olmayanHesap_404Donmeli() throws Exception {
        // API-22 | Bölüm 7
        String no = OLMAYAN_HESAP;
        hataBekle(gonder("/api/accounts/" + no + "/freeze", null), 404);
    }

    @Tag("hata")
    @Test
    void freeze_zatenDondurulmus_409Donmeli() throws Exception {
        // API-23 | R-5.1 | Rapor: H-09
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/freeze", null);
        hataBekle(gonder("/api/accounts/" + no + "/freeze", null), 409);
    }

    @Test
    void unfreeze_dondurulmusHesap_200Donmeli() throws Exception {
        // API-24 | R-6.2
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/freeze", null);
        gonder("/api/accounts/" + no + "/unfreeze", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void unfreeze_aktifHesap_409Donmeli() throws Exception {
        // API-25 | R-6.1
        String no = hesapAc("STANDARD", 1000.0);
        hataBekle(gonder("/api/accounts/" + no + "/unfreeze", null), 409);
    }

    @Test
    void close_sifirBakiye_200Donmeli() throws Exception {
        // API-26 | R-7.3
        String no = hesapAc("STANDARD", 0.0);
        gonder("/api/accounts/" + no + "/close", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void close_zatenKapali_409Donmeli() throws Exception {
        // API-27 | R-7.1
        String no = hesapAc("STANDARD", 0.0);
        gonder("/api/accounts/" + no + "/close", null);
        hataBekle(gonder("/api/accounts/" + no + "/close", null), 409);
    }

    @Tag("hata")
    @Test
    void close_bakiyeliHesap_409Donmeli() throws Exception {
        // API-28 | R-7.2 | Rapor: H-08
        String no = hesapAc("STANDARD", 1000.0);
        hataBekle(gonder("/api/accounts/" + no + "/close", null), 409);
    }

    // ===================== POST /api/accounts/{no}/interest =====================

    @Test
    void interest_aktifHesap_200Donmeli() throws Exception {
        // API-29 | R-8.4
        String no = hesapAc("STANDARD", 1200.0);
        gonder("/api/accounts/" + no + "/interest", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1203.0));
    }

    @Test
    void interest_dondurulmusHesap_409Donmeli() throws Exception {
        // API-30 | R-8.1
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/freeze", null);
        hataBekle(gonder("/api/accounts/" + no + "/interest", null), 409);
        bakiyeBekle(no, 1000.0);
    }

    // ===================== İşlem geçmişi (iki yol) =====================

    @Test
    void transactions_yenidenEskiye_200Donmeli() throws Exception {
        // API-31 | R-9.2, R-9.3
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/deposit", tutar(500.0));
        gonder("/api/accounts/" + no + "/withdraw", tutar(200.0));
        mockMvc.perform(get("/api/accounts/" + no + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].balanceAfter").value(1300.0))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"));
    }

    @Test
    void transactions_olmayanHesap_404Donmeli() throws Exception {
        // API-32 | R-9.1
        hataBekle(mockMvc.perform(get("/api/accounts/" + OLMAYAN_HESAP + "/transactions")), 404);
    }

    @Test
    void transactionsAlternatifYol_200Donmeli() throws Exception {
        // API-33 | API Referansı: ilk yol ile aynı sonuç
        String no = hesapAc("STANDARD", 1000.0);
        gonder("/api/accounts/" + no + "/deposit", tutar(500.0));
        gonder("/api/accounts/" + no + "/withdraw", tutar(200.0));
        mockMvc.perform(get("/api/transactions/" + no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].balanceAfter").value(1300.0))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"));
    }

    @Test
    void transactionsAlternatifYol_olmayanHesap_404Donmeli() throws Exception {
        // API-34 | R-9.1
        hataBekle(mockMvc.perform(get("/api/transactions/" + OLMAYAN_HESAP)), 404);
    }

    // ===================== POST /api/transactions/transfer =====================

    @Test
    void transfer_gecerliIstek_200Donmeli() throws Exception {
        // API-35 | R-4.6
        String kaynak = hesapAc("STANDARD", 1000.0);
        String hedef = hesapAc("STANDARD", 0.0);
        transfer(kaynak, hedef, 250.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromAccount").value(kaynak))
                .andExpect(jsonPath("$.toAccount").value(hedef))
                .andExpect(jsonPath("$.amount").value(250.0));
        bakiyeBekle(kaynak, 750.0);
        bakiyeBekle(hedef, 250.0);
    }

    @Test
    void transfer_eksikAlan_400Donmeli() throws Exception {
        // API-36 | Bölüm 7
        hataBekle(gonder(TRANSFER, tutar(10.0)), 400);
    }

    @Tag("hata")
    @Test
    void transfer_ayniHesap_400Donmeli() throws Exception {
        // API-37 | R-4.4 | Rapor: H-11
        String kaynak = hesapAc("STANDARD", 1000.0);
        hataBekle(transfer(kaynak, kaynak, 10.0), 400);
    }

    @Test
    void transfer_olmayanHedef_404Donmeli() throws Exception {
        // API-38 | R-4.2
        String kaynak = hesapAc("STANDARD", 1000.0);
        hataBekle(transfer(kaynak, OLMAYAN_HESAP, 10.0), 404);
        bakiyeBekle(kaynak, 1000.0);
    }

    @Test
    void transfer_kaynakDondurulmus_409Donmeli() throws Exception {
        // API-39 | R-4.3
        String kaynak = hesapAc("STANDARD", 1000.0);
        String hedef = hesapAc("STANDARD", 0.0);
        gonder("/api/accounts/" + kaynak + "/freeze", null);
        hataBekle(transfer(kaynak, hedef, 10.0), 409);
        bakiyeBekle(hedef, 0.0);
    }

    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_409Donmeli() throws Exception {
        // API-40 | R-4.3 | Rapor: H-10
        String kaynak = hesapAc("STANDARD", 1000.0);
        String hedef = hesapAc("STANDARD", 0.0);
        gonder("/api/accounts/" + hedef + "/freeze", null);
        hataBekle(transfer(kaynak, hedef, 10.0), 409);
    }

    @Test
    void transfer_yetersizBakiye_422Donmeli() throws Exception {
        // API-41 | R-4.5, G-5
        String kaynak = hesapAc("STANDARD", 1000.0);
        String hedef = hesapAc("STANDARD", 0.0);
        hataBekle(transfer(kaynak, hedef, 1000.01), 422);
        bakiyeBekle(kaynak, 1000.0);
        bakiyeBekle(hedef, 0.0);
    }

    // ===================== Yardımcı metotlar =====================

    /** POST isteği gönderir; govde null ise gövdesiz istek atılır. */
    private ResultActions gonder(String yol, String govde) throws Exception {
        MockHttpServletRequestBuilder istek = post(yol);
        if (govde != null) {
            istek.contentType(MediaType.APPLICATION_JSON).content(govde);
        }
        return mockMvc.perform(istek);
    }

    private ResultActions transfer(String kaynak, String hedef, double tutar) throws Exception {
        return gonder(TRANSFER, "{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef
                + "\",\"amount\":" + tutar + "}");
    }

    private String hesapAc(String tur, double bakiye) throws Exception {
        String yanit = gonder("/api/accounts", hesapJson(tur, bakiye))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(yanit, "$.accountNumber");
    }

    private String hesapJson(String tur, double bakiye) {
        return "{\"ownerName\":\"Entegrasyon Testi\",\"accountType\":\"" + tur
                + "\",\"initialBalance\":" + bakiye + "}";
    }

    private String tutar(double tutar) {
        return "{\"amount\":" + tutar + "}";
    }

    /** HTTP kodunu ve Bölüm 7'deki hata gövdesinin alanlarını doğrular. */
    private void hataBekle(ResultActions sonuc, int kod) throws Exception {
        sonuc.andExpect(status().is(kod))
                .andExpect(jsonPath("$.status").value(kod))
                .andExpect(jsonPath("$.error").isNotEmpty())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    private void bakiyeBekle(String no, double beklenen) throws Exception {
        mockMvc.perform(get("/api/accounts/" + no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(beklenen));
    }
}
