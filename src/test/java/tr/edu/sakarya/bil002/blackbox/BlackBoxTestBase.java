package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testleri için ortak yardımcılar. Yalnızca docs/GEREKSINIMLER.md esas alınır.
 *
 * <p>Gereksinimler §7'deki hata sınıfları servis katmanında şu istisnalara karşılık gelir
 * (GlobalExceptionHandler eşlemesi, yani API sözleşmesi):
 * 400 → IllegalArgumentException, 404 → AccountNotFoundException,
 * 409 → InvalidAccountStateException, 422 → InsufficientBalanceException / LimitExceededException.
 *
 * <p>Testler aynı bellek içi veritabanını paylaştığı için her test kendi yeni hesabını açar.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
abstract class BlackBoxTestBase {

    protected static final double TOLERANS = 0.001;
    protected static final String STANDARD = "STANDARD";
    protected static final String PREMIUM = "PREMIUM";
    protected static final String OLMAYAN_HESAP = "1000000000";

    @Autowired
    protected AccountService accountService;

    protected Account yeniHesap(String tur, double baslangicBakiye) {
        return accountService.createAccount("Test Kullanici", tur, baslangicBakiye);
    }

    protected String yeniHesapNo(String tur, double baslangicBakiye) {
        return yeniHesap(tur, baslangicBakiye).getAccountNumber();
    }

    protected String dondurulmusHesapNo(double baslangicBakiye) {
        String no = yeniHesapNo(STANDARD, baslangicBakiye);
        accountService.freezeAccount(no);
        return no;
    }

    protected String kapaliHesapNo() {
        String no = yeniHesapNo(STANDARD, 0.0);
        accountService.closeAccount(no);
        return no;
    }

    protected double bakiye(String hesapNo) {
        return accountService.getAccount(hesapNo).getBalance();
    }

    protected AccountStatus durum(String hesapNo) {
        return accountService.getAccount(hesapNo).getStatus();
    }

    protected List<Transaction> gecmis(String hesapNo) {
        return accountService.getTransactionHistory(hesapNo);
    }

    /** Gereksinimler §7: yetersiz bakiye / yatırma limiti / günlük limit → 422 grubundaki istisnalar. */
    protected void assert422(Executable islem) {
        RuntimeException ex = assertThrows(RuntimeException.class, islem);
        assertTrue(ex instanceof InsufficientBalanceException || ex instanceof LimitExceededException,
                "422 grubunda (yetersiz bakiye / limit) bir istisna bekleniyordu, gelen: " + ex.getClass().getName());
    }
}
