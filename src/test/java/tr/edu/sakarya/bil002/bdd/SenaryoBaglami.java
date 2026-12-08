package tr.edu.sakarya.bil002.bdd;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import io.cucumber.spring.ScenarioScope;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Bir senaryo boyunca adım sınıfları arasında paylaşılan durum (her senaryoda yeniden oluşturulur).
 * Senaryolarda hesaplar müşteri adıyla ("Ayşe") anılır; hesap numarası burada tutulur.
 */
@Component
@ScenarioScope
public class SenaryoBaglami {

    /** Sistemde bulunmayan bir hesap numarası (10 hane, ilk hane 0 değil). */
    static final String OLMAYAN_HESAP_NO = "1000000000";

    @Autowired
    private AccountService accountService;

    private final Map<String, String> hesaplar = new HashMap<>();
    private final Map<String, Double> islemOncesiBakiyeler = new HashMap<>();
    private Exception sonHata;

    void hesapKaydet(String ad, String hesapNo) {
        hesaplar.put(ad, hesapNo);
    }

    String hesapNo(String ad) {
        String no = hesaplar.get(ad);
        if (no == null) {
            throw new IllegalStateException("Senaryoda '" + ad + "' adlı bir hesap tanımlanmadı");
        }
        return no;
    }

    double bakiye(String ad) {
        return accountService.getAccount(hesapNo(ad)).getBalance();
    }

    double islemOncesiBakiye(String ad) {
        return islemOncesiBakiyeler.get(ad);
    }

    Exception sonHata() {
        return sonHata;
    }

    /**
     * Bir iş işlemini çalıştırır: önce tüm hesapların bakiyesini kaydeder (G-4 kontrolü için),
     * işlem bir istisna fırlatırsa senaryoyu kırmak yerine istisnayı saklar.
     */
    void islemYap(Runnable islem) {
        islemOncesiBakiyeler.clear();
        hesaplar.forEach((ad, no) -> accountService.findAccount(no)
                .ifPresent(h -> islemOncesiBakiyeler.put(ad, h.getBalance())));
        sonHata = null;
        try {
            islem.run();
        } catch (RuntimeException e) {
            sonHata = e;
        }
    }

    /** Gereksinimler §7'deki hata sınıflarını iş diline çevirir. */
    static String gerekce(Exception e) {
        if (e instanceof IllegalArgumentException) {
            return "geçersiz girdi";
        }
        if (e instanceof AccountNotFoundException) {
            return "hesap bulunamadı";
        }
        if (e instanceof InvalidAccountStateException) {
            return "hesap durumu uygun değil";
        }
        if (e instanceof InsufficientBalanceException || e instanceof LimitExceededException) {
            return "bakiye veya limit yetersiz";
        }
        return "beklenmeyen hata: " + e.getClass().getSimpleName();
    }
}
