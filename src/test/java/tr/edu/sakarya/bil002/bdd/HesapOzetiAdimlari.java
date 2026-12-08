package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import tr.edu.sakarya.bil002.dto.AccountSummary;
import tr.edu.sakarya.bil002.service.AccountService;

/** hesap_ozeti.feature adımları (TDD ile eklenen özellik). */
public class HesapOzetiAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    private AccountSummary ozet;

    @When("{string} hesabının özeti sorgulanır")
    public void ozetSorgulanir(String ad) {
        baglam.islemYap(() -> ozet = accountService.getSummary(baglam.hesapNo(ad)));
    }

    @Then("özette toplam yatırılan {double} TL, toplam çekilen {double} TL ve işlem sayısı {int} olmalı")
    public void ozetDegerleri(double yatirilan, double cekilen, int adet) {
        assertEquals(yatirilan, ozet.totalDeposited(), 0.001);
        assertEquals(cekilen, ozet.totalWithdrawn(), 0.001);
        assertEquals(adet, ozet.transactionCount());
    }
}
