package tr.edu.sakarya.bil002.bdd;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.When;

import tr.edu.sakarya.bil002.service.AccountService;

/** para_yatirma.feature, para_cekme.feature ve faiz.feature eylem adımları. */
public class ParaIslemleriAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} hesabına {double} TL yatırılır")
    public void paraYatirilir(String ad, double tutar) {
        baglam.islemYap(() -> accountService.deposit(baglam.hesapNo(ad), tutar));
    }

    @When("{string} hesabından {double} TL çekilir")
    public void paraCekilir(String ad, double tutar) {
        baglam.islemYap(() -> accountService.withdraw(baglam.hesapNo(ad), tutar));
    }

    @When("{string} hesabına aylık faiz uygulanır")
    public void faizUygulanir(String ad) {
        baglam.islemYap(() -> accountService.calculateInterest(baglam.hesapNo(ad)));
    }
}
