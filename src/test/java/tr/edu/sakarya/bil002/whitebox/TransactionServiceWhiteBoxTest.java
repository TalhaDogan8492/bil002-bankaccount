package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.dto.AccountSummary;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * TransactionService beyaz kutu testleri.
 *
 * <p>Uygulama hiçbir zaman FAILED kayıt üretmediği için (H-09) getSummary/getDailyWithdrawalTotal içindeki
 * "status == SUCCESS → false" dalına servis üzerinden ulaşılamaz. Başlangıç durumu doğrudan depoya
 * FAILED kayıt eklenerek kurulur.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class TransactionServiceWhiteBoxTest {

    private static final double TOLERANS = 0.001;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    @DisplayName("WB-46 getSummary: FAILED kayıt toplama girmez, sayıya girer (SUCCESS false dalı)")
    void getSummary_failedKayitToplamaGirmez() {
        String no = accountService.createAccount("Ozet WB", "STANDARD", 500.0).getAccountNumber();
        accountService.deposit(no, 100.0);
        transactionRepository.save(new Transaction(no, TransactionType.DEPOSIT, 999.0, 600.0,
                "Reddedilen yatırma", TransactionStatus.FAILED));

        AccountSummary ozet = transactionService.getSummary(no);
        assertEquals(100.0, ozet.totalDeposited(), TOLERANS);
        assertEquals(0.0, ozet.totalWithdrawn(), TOLERANS);
        assertEquals(2, ozet.transactionCount());
    }

    @Test
    @DisplayName("WB-47 getDailyWithdrawalTotal: FAILED çekim denemeleri günlük toplama girmez — §3")
    void getDailyWithdrawalTotal_failedSayilmaz() {
        String no = accountService.createAccount("Limit WB", "STANDARD", 1000.0).getAccountNumber();
        accountService.withdraw(no, 300.0);
        transactionRepository.save(new Transaction(no, TransactionType.WITHDRAWAL, 9000.0, 700.0,
                "Reddedilen çekim", TransactionStatus.FAILED));

        assertEquals(300.0, transactionService.getDailyWithdrawalTotal(no), TOLERANS);
    }
}
