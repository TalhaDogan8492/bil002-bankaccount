package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

import com.jayway.jsonpath.JsonPath;

/**
 * Entegrasyon testleri için ortak yardımcılar. Testler gerçek HTTP katmanından (MockMvc) veritabanına kadar
 * tüm akışı kullanır; başlangıç durumu da yalnızca API çağrılarıyla kurulur.
 * Beklenen kodlar: docs/API.md ve Gereksinimler §7.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
abstract class ApiTestBase {

    protected static final String OLMAYAN_HESAP = "1000000000";

    @Autowired
    protected MockMvc mockMvc;

    protected ResultActions postJson(String url, String govde, Object... degiskenler) throws Exception {
        return mockMvc.perform(post(url, degiskenler).contentType(MediaType.APPLICATION_JSON).content(govde));
    }

    protected ResultActions postBos(String url, Object... degiskenler) throws Exception {
        return mockMvc.perform(post(url, degiskenler));
    }

    protected ResultActions getIstek(String url, Object... degiskenler) throws Exception {
        return mockMvc.perform(get(url, degiskenler));
    }

    /** POST /api/accounts ile hesap açar, hesap numarasını döner. */
    protected String hesapAc(String tur, double bakiye) throws Exception {
        String yanit = postJson("/api/accounts",
                "{\"ownerName\":\"Entegrasyon Test\",\"accountType\":\"" + tur + "\",\"initialBalance\":" + bakiye + "}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(yanit, "$.accountNumber");
    }

    protected String dondurulmusHesapAc(double bakiye) throws Exception {
        String no = hesapAc("STANDARD", bakiye);
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isOk());
        return no;
    }

    protected String kapaliHesapAc() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        postBos("/api/accounts/{no}/close", no).andExpect(status().isOk());
        return no;
    }

    protected String tutar(double deger) {
        return "{\"amount\":" + deger + "}";
    }

    protected double bakiye(String no) throws Exception {
        String yanit = getIstek("/api/accounts/{no}", no).andReturn().getResponse().getContentAsString();
        Number deger = JsonPath.read(yanit, "$.balance");
        return deger.doubleValue();
    }

    /** Gereksinimler §7: hata yanıtı timestamp, status, error, message, path alanlarını içerir. */
    protected ResultMatcher hataGovdesi(int kod) {
        return sonuc -> {
            jsonPath("$.status").value(kod).match(sonuc);
            jsonPath("$.error").isNotEmpty().match(sonuc);
            jsonPath("$.message").isNotEmpty().match(sonuc);
            jsonPath("$.path").isNotEmpty().match(sonuc);
            jsonPath("$.timestamp").isNotEmpty().match(sonuc);
        };
    }
}
