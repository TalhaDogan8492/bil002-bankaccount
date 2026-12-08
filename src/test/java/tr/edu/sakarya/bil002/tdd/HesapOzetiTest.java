package tr.edu.sakarya.bil002.tdd;

import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD özelliği: GET /api/accounts/{accountNumber}/summary — hesap özeti.
 *
 * <p>Özellik tanımı (öğrenci tarafından belirlendi):
 * <ul>
 *   <li>totalDeposited: başarılı (SUCCESS) DEPOSIT işlemlerinin toplamı</li>
 *   <li>totalWithdrawn: başarılı (SUCCESS) WITHDRAWAL işlemlerinin toplamı</li>
 *   <li>transactionCount: hesabın işlem geçmişindeki tüm kayıtların sayısı</li>
 *   <li>Açılış bakiyesi işlem olmadığı için (R-1.7) toplamlara katılmaz; transfer ve faiz
 *       toplamlara girmez ama işlem sayısına girer.</li>
 *   <li>Hesap yoksa 404; hesap durumu (ACTIVE/FROZEN/CLOSED) sorgulamayı engellemez.</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
class HesapOzetiTest {

    private static final double TOLERANS = 0.001;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    @DisplayName("TDD-01 Özet: yatırma ve çekme toplamları ile işlem sayısı döner")
    void ozet_yatirmaVeCekmeToplamlari() throws Exception {
        String no = accountService.createAccount("Ozet Test", "STANDARD", 1000.0).getAccountNumber();
        accountService.deposit(no, 1000.0);
        accountService.deposit(no, 500.0);
        accountService.withdraw(no, 200.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.totalDeposited").value(closeTo(1500.0, TOLERANS)))
                .andExpect(jsonPath("$.totalWithdrawn").value(closeTo(200.0, TOLERANS)))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    @DisplayName("TDD-02 Özet: hiç işlemi olmayan hesapta toplamlar 0, işlem sayısı 0")
    void ozet_islemYok_sifirlar() throws Exception {
        String no = accountService.createAccount("Ozet Test", "PREMIUM", 250.0).getAccountNumber();

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    @DisplayName("TDD-03 Özet: transfer ve faiz toplamlara girmez, işlem sayısına girer")
    void ozet_transferVeFaizToplamlaraGirmez() throws Exception {
        String no = accountService.createAccount("Ozet Test", "STANDARD", 12000.0).getAccountNumber();
        String diger = accountService.createAccount("Ozet Diger", "STANDARD", 0.0).getAccountNumber();
        accountService.deposit(no, 100.0);
        accountService.transfer(no, diger, 2000.0);
        accountService.calculateInterest(no);

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(closeTo(100.0, TOLERANS)))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    @DisplayName("TDD-04 Özet: dondurulmuş hesabın özeti sorgulanabilir")
    void ozet_dondurulmusHesap_sorgulanabilir() throws Exception {
        String no = accountService.createAccount("Ozet Test", "STANDARD", 0.0).getAccountNumber();
        accountService.deposit(no, 300.0);
        accountService.freezeAccount(no);

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(closeTo(300.0, TOLERANS)));
    }

    @Test
    @DisplayName("TDD-05 Özet: olmayan hesap için 404 döner")
    void ozet_olmayanHesap_404() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/summary", "1000000000"))
                .andExpect(status().isNotFound());
    }
}
