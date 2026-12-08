package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;

import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Birden fazla feature dosyasında kullanılan ortak adımlar: hesap hazırlama ve sonuç doğrulama.
 * İşleme özgü adımlar (yatırma, çekme, transfer ...) kendi sınıflarındadır.
 */
public class OrtakHesapAdimlari {

    private static final double TOLERANS = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    // ===================== Başlangıç durumu =====================

    @Given("{string} adına {word} türünde {double} TL bakiyeli bir hesap açılmış")
    public void hesapAcilmis(String ad, String tur, double bakiye) {
        baglam.hesapKaydet(ad, accountService.createAccount(ad, tur, bakiye).getAccountNumber());
    }

    @Given("{string} hesabı dondurulmuş")
    public void hesapDondurulmus(String ad) {
        accountService.freezeAccount(baglam.hesapNo(ad));
    }

    @Given("{string} hesabı kapatılmış")
    public void hesapKapatilmis(String ad) {
        accountService.closeAccount(baglam.hesapNo(ad));
    }

    @Given("{string} adına kayıtlı bir hesap sistemde bulunmuyor")
    public void hesapBulunmuyor(String ad) {
        baglam.hesapKaydet(ad, SenaryoBaglami.OLMAYAN_HESAP_NO);
    }

    // ===================== Sonuç doğrulama =====================

    @Then("işlem başarılı olmalı")
    public void islemBasariliOlmali() {
        assertNull(baglam.sonHata(), () -> "İşlemin başarılı olması bekleniyordu, reddedildi: "
                + SenaryoBaglami.gerekce(baglam.sonHata()) + " (" + baglam.sonHata().getMessage() + ")");
    }

    @Then("işlem {string} gerekçesiyle reddedilmeli")
    public void islemReddedilmeli(String beklenenGerekce) {
        assertNotNull(baglam.sonHata(), "İşlemin reddedilmesi bekleniyordu ama başarılı oldu");
        assertEquals(beklenenGerekce, SenaryoBaglami.gerekce(baglam.sonHata()));
    }

    @Then("{string} hesabının bakiyesi {double} TL olmalı")
    public void bakiyeOlmali(String ad, double beklenen) {
        assertEquals(beklenen, baglam.bakiye(ad), TOLERANS);
    }

    @Then("{string} hesabının bakiyesi değişmemiş olmalı")
    public void bakiyeDegismemisOlmali(String ad) {
        assertEquals(baglam.islemOncesiBakiye(ad), baglam.bakiye(ad), TOLERANS);
    }

    @Then("{string} hesabının durumu {word} olmalı")
    public void durumOlmali(String ad, String durum) {
        assertEquals(AccountStatus.valueOf(durum), accountService.getAccount(baglam.hesapNo(ad)).getStatus());
    }

    @Then("{string} hesabının işlem geçmişinde {int} kayıt bulunmalı")
    public void kayitSayisi(String ad, int adet) {
        assertEquals(adet, accountService.getTransactionHistory(baglam.hesapNo(ad)).size());
    }

    @Then("{string} hesabının son işlemi {word} türünde ve {word} durumunda olmalı")
    public void sonIslem(String ad, String tur, String durum) {
        List<Transaction> gecmis = accountService.getTransactionHistory(baglam.hesapNo(ad));
        assertFalse(gecmis.isEmpty(), "İşlem geçmişi boş");
        assertEquals(TransactionType.valueOf(tur), gecmis.get(0).getType());
        assertEquals(TransactionStatus.valueOf(durum), gecmis.get(0).getStatus());
    }
}
