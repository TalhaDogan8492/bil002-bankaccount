package tr.edu.sakarya.bil002.bdd;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.When;

import tr.edu.sakarya.bil002.service.AccountService;

/** transfer.feature eylem adımları. */
public class TransferAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} hesabından {string} hesabına {double} TL transfer edilir")
    public void transferEdilir(String kaynak, String hedef, double tutar) {
        baglam.islemYap(() -> accountService.transfer(baglam.hesapNo(kaynak), baglam.hesapNo(hedef), tutar));
    }
}
