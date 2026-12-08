package tr.edu.sakarya.bil002.bdd;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;

import tr.edu.sakarya.bil002.service.AccountService;

/** hesap_durumu.feature adımları: dondurma, çözme, kapatma. */
public class HesapDurumuAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    /** Senaryo Taslağı için: başlangıç durumu tablo sütunundan gelir (ACTIVE / FROZEN / CLOSED). */
    @Given("{string} hesabı {word} durumuna getirilmiş")
    public void durumunaGetirilmis(String ad, String durum) {
        String no = baglam.hesapNo(ad);
        switch (durum) {
            case "ACTIVE":
                break;
            case "FROZEN":
                accountService.freezeAccount(no);
                break;
            case "CLOSED":
                accountService.closeAccount(no);
                break;
            default:
                throw new IllegalArgumentException("Bilinmeyen durum: " + durum);
        }
    }

    @When("{string} hesabı için {word} işlemi yapılır")
    public void durumIslemi(String ad, String islem) {
        String no = baglam.hesapNo(ad);
        baglam.islemYap(() -> {
            switch (islem) {
                case "dondurma":
                    accountService.freezeAccount(no);
                    break;
                case "çözme":
                    accountService.unfreezeAccount(no);
                    break;
                case "kapatma":
                    accountService.closeAccount(no);
                    break;
                default:
                    throw new IllegalStateException("Bilinmeyen işlem: " + islem);
            }
        });
    }
}
