package tr.edu.sakarya.bil002.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Entegrasyon testleri: TransactionController (POST /api/transactions/transfer, GET /api/transactions/{no}).
 */
class TransactionControllerIntegrationTest extends ApiTestBase {

    private static final double TOLERANS = 0.001;

    private String transferGovdesi(String kaynak, String hedef, double tutar) {
        return "{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":" + tutar + "}";
    }

    @Test
    @DisplayName("API-38 POST /transfer geçerli → 200, başarı mesajı; iki bakiye güncellenir")
    void transfer_gecerli_200() throws Exception {
        String a = hesapAc("STANDARD", 1000.0);
        String b = hesapAc("PREMIUM", 200.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 250))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(a))
                .andExpect(jsonPath("$.toAccount").value(b))
                .andExpect(jsonPath("$.amount").value(250.0));
        assertEquals(750.0, bakiye(a), TOLERANS);
        assertEquals(450.0, bakiye(b), TOLERANS);
    }

    @Test
    @DisplayName("API-39 POST /transfer eksik alan / bozuk JSON → 400")
    void transfer_eksikAlan_400() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        postJson("/api/transactions/transfer", "{\"toAccount\":\"" + a + "\",\"amount\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(hataGovdesi(400));
        postJson("/api/transactions/transfer", "{\"fromAccount\":\"" + a + "\",\"toAccount\":\"" + a + "\"}")
                .andExpect(status().isBadRequest());
        postJson("/api/transactions/transfer", "{\"fromAccount\":").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-40 POST /transfer amount <= 0 → 400, bakiyeler değişmez")
    void transfer_gecersizTutar_400() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        String b = hesapAc("STANDARD", 0.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 0)).andExpect(status().isBadRequest());
        postJson("/api/transactions/transfer", transferGovdesi(a, b, -50)).andExpect(status().isBadRequest());
        assertEquals(100.0, bakiye(a), TOLERANS);
        assertEquals(0.0, bakiye(b), TOLERANS);
    }

    @Test
    @DisplayName("API-41 POST /transfer olmayan hedef → 404, kaynak bakiyesi değişmez")
    void transfer_olmayanHedef_404() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, OLMAYAN_HESAP, 10))
                .andExpect(status().isNotFound())
                .andExpect(hataGovdesi(404));
        assertEquals(100.0, bakiye(a), TOLERANS);
    }

    @Test
    @DisplayName("API-42 POST /transfer dondurulmuş kaynak → 409")
    void transfer_dondurulmusKaynak_409() throws Exception {
        String a = dondurulmusHesapAc(100.0);
        String b = hesapAc("STANDARD", 0.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 10))
                .andExpect(status().isConflict())
                .andExpect(hataGovdesi(409));
    }

    @Test
    @DisplayName("API-43 POST /transfer yetersiz bakiye → 422")
    void transfer_yetersizBakiye_422() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        String b = hesapAc("STANDARD", 0.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 100.01))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(hataGovdesi(422));
    }

    @Test
    @Tag("hata") // H-04 (R-4.4, §7)
    @DisplayName("API-44 POST /transfer aynı hesap → 400 beklenir")
    void transfer_ayniHesap_400() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, a, 10)).andExpect(status().isBadRequest());
    }

    @Test
    @Tag("hata") // H-05 (R-4.3)
    @DisplayName("API-45 POST /transfer kapalı hedef → 409 beklenir, gönderenin parası kaybolmamalı")
    void transfer_kapaliHedef_409() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        String b = kapaliHesapAc();
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 60)).andExpect(status().isConflict());
        assertEquals(100.0, bakiye(a), TOLERANS);
    }

    @Test
    @DisplayName("API-46 GET /api/transactions/{no} → 200 ve iki hesapta da TRANSFER kaydı; olmayan hesap → 404")
    void history_alternatifYol() throws Exception {
        String a = hesapAc("STANDARD", 500.0);
        String b = hesapAc("STANDARD", 0.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 100)).andExpect(status().isOk());
        getIstek("/api/transactions/{no}", a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].balanceAfter").value(400.0));
        getIstek("/api/transactions/{no}", b)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].balanceAfter").value(100.0));
        getIstek("/api/transactions/{no}", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }
}
