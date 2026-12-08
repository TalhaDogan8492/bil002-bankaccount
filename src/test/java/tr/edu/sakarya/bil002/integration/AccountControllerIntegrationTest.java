package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akış (AccountController).
 * Her endpoint için en az bir başarılı ve bir hatalı istek. Beklenen kodlar: docs/API.md, Gereksinimler §7.
 */
class AccountControllerIntegrationTest extends ApiTestBase {

    private static final double TOLERANS = 0.001;

    // ===================== POST /api/accounts =====================

    @Test
    @DisplayName("API-01 POST /api/accounts geçerli istek → 201, ACTIVE hesap ve 10 haneli numara")
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ayşe Yılmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000}")
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accountNumber").value(matchesPattern("^[1-9][0-9]{9}$")))
                .andExpect(jsonPath("$.ownerName").value("Ayşe Yılmaz"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"));
    }

    @Test
    @DisplayName("API-02 POST /api/accounts initialBalance gönderilmezse bakiye 0.0 → 201")
    void createAccount_baslangicBakiyesiYok_201() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"PREMIUM\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    @DisplayName("API-03 POST /api/accounts geçersiz hesap türü → 400 ve standart hata gövdesi")
    void createAccount_gecersizTur_400() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"GOLD\",\"initialBalance\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(hataGovdesi(400))
                .andExpect(jsonPath("$.path").value("/api/accounts"));
    }

    @Test
    @DisplayName("API-04 POST /api/accounts boş ad / eksik alan → 400")
    void createAccount_bosAdVeEksikAlan_400() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"\",\"accountType\":\"STANDARD\"}")
                .andExpect(status().isBadRequest());
        postJson("/api/accounts", "{\"accountType\":\"STANDARD\"}")
                .andExpect(status().isBadRequest());
        postJson("/api/accounts", "{\"ownerName\":\"Ali\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-05 POST /api/accounts bozuk JSON → 400")
    void createAccount_bozukJson_400() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",")
                .andExpect(status().isBadRequest())
                .andExpect(hataGovdesi(400));
    }

    @Test
    @Tag("hata") // H-08 (R-1.4)
    @DisplayName("API-06 POST /api/accounts negatif başlangıç bakiyesi → 400 beklenir")
    void createAccount_negatifBakiye_400() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-100}")
                .andExpect(status().isBadRequest());
    }

    // ===================== GET /api/accounts, GET /api/accounts/{no} =====================

    @Test
    @DisplayName("API-07 GET /api/accounts → 200, dizi yeni açılan hesabı içerir")
    void getAllAccounts_200() throws Exception {
        String no = hesapAc("STANDARD", 10.0);
        getIstek("/api/accounts")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].accountNumber").value(hasItem(no)));
    }

    @Test
    @DisplayName("API-08 GET /api/accounts/{no} mevcut hesap → 200 ve hesap bilgisi — R-10.1")
    void getAccount_mevcut_200() throws Exception {
        String no = hesapAc("PREMIUM", 250.0);
        getIstek("/api/accounts/{no}", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.accountType").value("PREMIUM"));
    }

    @Test
    @Tag("hata") // H-15 (R-10.2, §7): olmayan hesap için 404 yerine 200 ve boş gövde dönüyor
    @DisplayName("API-09 GET /api/accounts/{no} olmayan hesap → 404 ve JSON hata gövdesi — R-10.2")
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        getIstek("/api/accounts/{no}", OLMAYAN_HESAP)
                .andExpect(status().isNotFound())
                .andExpect(hataGovdesi(404));
    }

    // ===================== POST /deposit =====================

    @Test
    @DisplayName("API-10 POST /deposit aktif hesap → 200 ve güncel bakiye")
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        postJson("/api/accounts/{no}/deposit", tutar(500), no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(closeTo(1500.0, TOLERANS)));
    }

    @Test
    @DisplayName("API-11 POST /deposit amount eksik / sayı değil / bozuk JSON → 400")
    void deposit_eksikVeyaGecersizGovde_400() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/{no}/deposit", "{}", no).andExpect(status().isBadRequest()).andExpect(hataGovdesi(400));
        postJson("/api/accounts/{no}/deposit", "{\"amount\":\"abc\"}", no).andExpect(status().isBadRequest());
        postJson("/api/accounts/{no}/deposit", "amount=5", no).andExpect(status().isBadRequest());
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("API-12 POST /deposit negatif tutar → 400")
    void deposit_negatif_400() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/{no}/deposit", tutar(-10), no).andExpect(status().isBadRequest());
    }

    @Test
    @Tag("hata") // H-01 (R-2.2)
    @DisplayName("API-13 POST /deposit amount = 0 → 400 beklenir")
    void deposit_sifir_400() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/{no}/deposit", tutar(0), no).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-14 POST /deposit olmayan hesap → 404")
    void deposit_olmayanHesap_404() throws Exception {
        postJson("/api/accounts/{no}/deposit", tutar(10), OLMAYAN_HESAP)
                .andExpect(status().isNotFound())
                .andExpect(hataGovdesi(404));
    }

    @Test
    @DisplayName("API-15 POST /deposit dondurulmuş hesap → 409")
    void deposit_dondurulmus_409() throws Exception {
        String no = dondurulmusHesapAc(100.0);
        postJson("/api/accounts/{no}/deposit", tutar(10), no)
                .andExpect(status().isConflict())
                .andExpect(hataGovdesi(409));
    }

    @Test
    @DisplayName("API-16 POST /deposit limit aşımı (STANDARD 10.000,01) → 422")
    void deposit_limitAsimi_422() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/{no}/deposit", tutar(10000.01), no)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(hataGovdesi(422));
    }

    // ===================== POST /withdraw =====================

    @Test
    @DisplayName("API-17 POST /withdraw geçerli → 200 ve güncel bakiye")
    void withdraw_gecerli_200() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        postJson("/api/accounts/{no}/withdraw", tutar(300), no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(closeTo(700.0, TOLERANS)));
    }

    @Test
    @DisplayName("API-18 POST /withdraw amount eksik veya 0 → 400")
    void withdraw_gecersizTutar_400() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/{no}/withdraw", "{}", no).andExpect(status().isBadRequest());
        postJson("/api/accounts/{no}/withdraw", tutar(0), no).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-19 POST /withdraw yetersiz bakiye → 422")
    void withdraw_yetersizBakiye_422() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/{no}/withdraw", tutar(100.01), no)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(hataGovdesi(422));
    }

    @Test
    @DisplayName("API-20 POST /withdraw günlük limit aşımı (STANDARD 5.000,01) → 422")
    void withdraw_gunlukLimit_422() throws Exception {
        String no = hesapAc("STANDARD", 9000.0);
        postJson("/api/accounts/{no}/withdraw", tutar(5000.01), no).andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("API-21 POST /withdraw olmayan hesap → 404")
    void withdraw_olmayanHesap_404() throws Exception {
        postJson("/api/accounts/{no}/withdraw", tutar(10), OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    @Test
    @Tag("hata") // H-03 (R-3.3)
    @DisplayName("API-22 POST /withdraw dondurulmuş hesap → 409 beklenir")
    void withdraw_dondurulmus_409() throws Exception {
        String no = dondurulmusHesapAc(100.0);
        postJson("/api/accounts/{no}/withdraw", tutar(10), no).andExpect(status().isConflict());
    }

    @Test
    @Tag("hata") // H-02 (R-3.4)
    @DisplayName("API-23 POST /withdraw bakiyenin tamamı → 200 ve bakiye 0 beklenir")
    void withdraw_tamBakiye_200() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/{no}/withdraw", tutar(100), no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(closeTo(0.0, TOLERANS)));
    }

    // ===================== POST /freeze, /unfreeze, /close =====================

    @Test
    @DisplayName("API-24 POST /freeze aktif hesap → 200, status FROZEN, bakiye korunur")
    void freeze_aktif_200() throws Exception {
        String no = hesapAc("STANDARD", 300.0);
        postBos("/api/accounts/{no}/freeze", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"))
                .andExpect(jsonPath("$.balance").value(300.0));
    }

    @Test
    @DisplayName("API-25 POST /freeze kapalı hesap → 409, olmayan hesap → 404")
    void freeze_hatali_409ve404() throws Exception {
        postBos("/api/accounts/{no}/freeze", kapaliHesapAc()).andExpect(status().isConflict());
        postBos("/api/accounts/{no}/freeze", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    @Test
    @Tag("hata") // H-07 (R-5.1)
    @DisplayName("API-26 POST /freeze zaten dondurulmuş hesap → 409 beklenir")
    void freeze_zatenDondurulmus_409() throws Exception {
        String no = dondurulmusHesapAc(0.0);
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("API-27 POST /unfreeze dondurulmuş hesap → 200, status ACTIVE")
    void unfreeze_dondurulmus_200() throws Exception {
        String no = dondurulmusHesapAc(50.0);
        postBos("/api/accounts/{no}/unfreeze", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("API-28 POST /unfreeze aktif hesap → 409, olmayan hesap → 404")
    void unfreeze_hatali_409ve404() throws Exception {
        postBos("/api/accounts/{no}/unfreeze", hesapAc("STANDARD", 0.0)).andExpect(status().isConflict());
        postBos("/api/accounts/{no}/unfreeze", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("API-29 POST /close bakiyesi 0 olan hesap → 200, status CLOSED")
    void close_sifirBakiye_200() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        postBos("/api/accounts/{no}/close", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("API-30 POST /close zaten kapalı → 409, olmayan hesap → 404")
    void close_hatali_409ve404() throws Exception {
        postBos("/api/accounts/{no}/close", kapaliHesapAc()).andExpect(status().isConflict());
        postBos("/api/accounts/{no}/close", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    @Test
    @Tag("hata") // H-06 (R-7.2)
    @DisplayName("API-31 POST /close bakiyesi olan hesap → 409 beklenir, bakiye ve durum korunur")
    void close_bakiyeli_409() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/close", no).andExpect(status().isConflict());
        getIstek("/api/accounts/{no}", no).andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    // ===================== POST /interest =====================

    @Test
    @DisplayName("API-32 POST /interest aktif hesap → 200, faiz eklenmiş bakiye (12.000 → 12.030)")
    void interest_aktif_200() throws Exception {
        String no = hesapAc("STANDARD", 12000.0);
        postBos("/api/accounts/{no}/interest", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(closeTo(12030.0, TOLERANS)));
    }

    @Test
    @DisplayName("API-33 POST /interest dondurulmuş hesap → 409, olmayan hesap → 404")
    void interest_hatali_409ve404() throws Exception {
        postBos("/api/accounts/{no}/interest", dondurulmusHesapAc(100.0)).andExpect(status().isConflict());
        postBos("/api/accounts/{no}/interest", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    @Test
    @Tag("hata") // H-10 (R-8.3)
    @DisplayName("API-34 POST /interest PREMIUM 1.000 → bakiye 1.004,17 beklenir")
    void interest_kurusYuvarlama_200() throws Exception {
        String no = hesapAc("PREMIUM", 1000.0);
        postBos("/api/accounts/{no}/interest", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(closeTo(1004.17, TOLERANS)));
    }

    // ===================== GET /transactions, GET /summary =====================

    @Test
    @DisplayName("API-35 GET /{no}/transactions → 200, en yeni işlem ilk sırada")
    void transactions_200_azalanSira() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        postJson("/api/accounts/{no}/deposit", tutar(500), no).andExpect(status().isOk());
        postJson("/api/accounts/{no}/withdraw", tutar(200), no).andExpect(status().isOk());
        getIstek("/api/accounts/{no}/transactions", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].balanceAfter").value(closeTo(1300.0, TOLERANS)))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"));
    }

    @Test
    @DisplayName("API-36 GET /{no}/transactions olmayan hesap → 404; işlemsiz hesap → boş dizi")
    void transactions_hatali_404veBos() throws Exception {
        getIstek("/api/accounts/{no}/transactions", OLMAYAN_HESAP).andExpect(status().isNotFound());
        getIstek("/api/accounts/{no}/transactions", hesapAc("STANDARD", 0.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("API-37 GET /{no}/summary → 200 (TDD özelliği); olmayan hesap → 404")
    void summary_200ve404() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/{no}/deposit", tutar(400), no).andExpect(status().isOk());
        getIstek("/api/accounts/{no}/summary", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(closeTo(400.0, TOLERANS)))
                .andExpect(jsonPath("$.transactionCount").value(1));
        getIstek("/api/accounts/{no}/summary", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }
}
