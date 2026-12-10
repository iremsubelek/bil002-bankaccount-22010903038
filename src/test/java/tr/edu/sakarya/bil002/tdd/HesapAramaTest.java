package tr.edu.sakarya.bil002.tdd;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD ile eklenen özellik: hesap sahibine göre arama, GET /api/accounts?owner=...
 * Kurallar: aranan metin adın içinde geçiyorsa hesap gelir (büyük/küçük harf duyarlı);
 * eşleşme yoksa 200 ve boş liste döner; owner verilmezse eskisi gibi tüm hesaplar listelenir.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HesapAramaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    /** Diğer testlerin hesaplarıyla karışmamak için her testte farklı olan ek. */
    private final String ek = UUID.randomUUID().toString().substring(0, 8);

    @Test
    void arama_adiIcerenHesaplariGetirir() throws Exception {
        String ayse1 = hesapAc("Ayşe" + ek + " Yılmaz");
        String ayse2 = hesapAc("Ayşe" + ek + " Demir");
        hesapAc("Mehmet" + ek + " Kaya");

        mockMvc.perform(get("/api/accounts").param("owner", "Ayşe" + ek))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].accountNumber", containsInAnyOrder(ayse1, ayse2)));
    }

    @Test
    void arama_eslesmeYoksa_bosListeDoner() throws Exception {
        hesapAc("Mehmet" + ek + " Kaya");

        mockMvc.perform(get("/api/accounts").param("owner", "Zeynep" + ek))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void ownerVerilmezse_tumHesaplarListelenir() throws Exception {
        String mehmet = hesapAc("Mehmet" + ek + " Kaya");

        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].accountNumber", hasItem(mehmet)));
    }

    private String hesapAc(String ad) {
        return accountService.createAccount(ad, "STANDARD", 100.0).getAccountNumber();
    }
}
