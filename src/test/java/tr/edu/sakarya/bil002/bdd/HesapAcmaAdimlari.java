package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/** hesap_acma.feature adımları. "belirtilmemiş" ifadesi alanın gönderilmediğini (null) anlatır. */
public class HesapAcmaAdimlari {

    private static final String BELIRTILMEMIS = "belirtilmemiş";

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    private Account acilanHesap;

    @When("{string} adına {string} türünde, başlangıç bakiyesi {string} olan bir hesap açılmak istenir")
    public void hesapAcilmakIstenir(String ad, String tur, String baslangic) {
        String sahip = BELIRTILMEMIS.equals(ad) ? null : ad;
        String hesapTuru = BELIRTILMEMIS.equals(tur) ? null : tur;
        Double bakiye = BELIRTILMEMIS.equals(baslangic) ? null : Double.valueOf(baslangic);
        baglam.islemYap(() -> acilanHesap = accountService.createAccount(sahip, hesapTuru, bakiye));
    }

    @Then("açılan hesabın bakiyesi {double} TL olmalı")
    public void acilanHesabinBakiyesi(double beklenen) {
        assertEquals(beklenen, acilanHesap.getBalance(), 0.001);
    }

    @Then("açılan hesap AKTİF durumda ve geçerli bir hesap numarasıyla oluşturulmuş olmalı")
    public void acilanHesapGecerli() {
        assertEquals(AccountStatus.ACTIVE, acilanHesap.getStatus());
        assertTrue(acilanHesap.getAccountNumber().matches("^[1-9][0-9]{9}$"),
                "Geçersiz hesap numarası: " + acilanHesap.getAccountNumber());
    }

    @Then("açılan hesap için işlem kaydı oluşturulmamış olmalı")
    public void islemKaydiYok() {
        assertTrue(accountService.getTransactionHistory(acilanHesap.getAccountNumber()).isEmpty());
    }
}
