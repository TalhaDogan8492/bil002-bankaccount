package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: AccountService kaynak kodundaki her if/else dalı ve her koşul için en az bir test.
 * Test adlarındaki WB-xx kimlikleri rapordaki dal tablosuyla (Bölüm 3) eşleşir.
 * Kapsama raporu: mvn test → target/site/jacoco/index.html
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double TOLERANS = 0.001;
    private static final String STANDARD = AccountService.STANDARD;
    private static final String PREMIUM = AccountService.PREMIUM;
    private static final String OLMAYAN_HESAP = "1000000000";

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    private String hesap(String tur, double bakiye) {
        return accountService.createAccount("Beyaz Kutu", tur, bakiye).getAccountNumber();
    }

    private double bakiye(String no) {
        return accountService.getAccount(no).getBalance();
    }

    // ===================== Şablondaki başlangıç metotları =====================

    @Test
    @DisplayName("WB-37 calculateInterest: PREMIUM.equals(tur) == false dalı → %3 (12.000 → 30,00)")
    void calculateInterest_standartHesap_dogruFaiz() {
        String no = hesap(STANDARD, 12000.0);
        accountService.calculateInterest(no);
        assertEquals(12030.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("WB-36 calculateInterest: PREMIUM.equals(tur) == true dalı → %5 (2.400 → 10,00)")
    void calculateInterest_premiumHesap_dogruFaiz() {
        String no = hesap(PREMIUM, 2400.0);
        accountService.calculateInterest(no);
        assertEquals(2410.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("WB-24/25 checkDailyWithdrawalLimit: STANDARD dalı, total > 5000 false/true")
    void withdraw_gunlukLimitKontrol_standart() {
        String no = hesap(STANDARD, 10000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 5000.0));
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 0.01));
        assertEquals(5000.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-11 (§3, R-3.5): PREMIUM dalında 'total >= limit' kullanılmış, '>' olmalı
    @DisplayName("WB-22 checkDailyWithdrawalLimit: PREMIUM dalı, total == 20000 kabul edilmeli")
    void withdraw_gunlukLimitKontrol_premium() {
        String no = hesap(PREMIUM, 30000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 20000.0));
        assertEquals(10000.0, bakiye(no), TOLERANS);
    }

    // ===================== createAccount =====================

    @Test
    @DisplayName("WB-01 createAccount: ownerName == null → true dalı (kısa devre)")
    void createAccount_adNull() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, STANDARD, 0.0));
    }

    @Test
    @DisplayName("WB-02 createAccount: ownerName.isBlank() == true dalı")
    void createAccount_adBosluk() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(" \t ", STANDARD, 0.0));
    }

    @Test
    @DisplayName("WB-03 createAccount: tür ne STANDARD ne PREMIUM → iki koşul da true, reddedilir")
    void createAccount_turGecersiz() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "VIP", 0.0));
    }

    @Test
    @DisplayName("WB-04 createAccount: tür STANDARD → ilk koşul false (kısa devre), ad kırpılarak kaydedilir")
    void createAccount_standartVeAdKirpilir() {
        Account a = accountService.createAccount("  Ali Veli  ", STANDARD, 10.0);
        assertEquals("Ali Veli", a.getOwnerName());
        assertEquals(STANDARD, a.getAccountType());
    }

    @Test
    @DisplayName("WB-05 createAccount: tür PREMIUM → ilk koşul true, ikinci false")
    void createAccount_premium() {
        assertEquals(PREMIUM, accountService.createAccount("Ali", PREMIUM, 10.0).getAccountType());
    }

    @Test
    @DisplayName("WB-06 createAccount: initialBalance != null dalı → verilen bakiye")
    void createAccount_baslangicVerilmis() {
        assertEquals(123.45, accountService.createAccount("Ali", STANDARD, 123.45).getBalance(), TOLERANS);
    }

    @Test
    @DisplayName("WB-07 createAccount: initialBalance == null dalı → 0.0")
    void createAccount_baslangicNull() {
        assertEquals(0.0, accountService.createAccount("Ali", STANDARD, null).getBalance(), TOLERANS);
    }

    @Test
    @Tag("hata") // H-08 (R-1.4): createAccount içinde negatif bakiye için hiçbir dal yok
    @DisplayName("WB-08 createAccount: negatif initialBalance için kontrol dalı yok → reddedilmeli")
    void createAccount_negatifBaslangicDaliYok() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", STANDARD, -50.0));
    }

    @Test
    @Tag("hata") // H-12 (R-1.5): generateAccountNumber benzersizlik kontrolü yapmıyor, sütunda unique kısıt yok
    @DisplayName("WB-09 generateAccountNumber: rastgele üretici aynı değeri verse de numaralar benzersiz olmalı")
    void createAccount_cakisanNumaraUretilmemeli() {
        Object hedef = AopTestUtils.getTargetObject(accountService);
        Random orijinal = (Random) ReflectionTestUtils.getField(hedef, "random");
        Random sabit = new Random() {
            @Override
            public long nextLong(long bound) {
                return 234_567_890L;
            }
        };
        ReflectionTestUtils.setField(hedef, "random", sabit);
        try {
            String ilk = accountService.createAccount("Ali", STANDARD, 0.0).getAccountNumber();
            String ikinci = accountService.createAccount("Veli", STANDARD, 0.0).getAccountNumber();
            assertNotEquals(ilk, ikinci, "İki hesaba aynı numara verildi: " + ilk);
        } finally {
            ReflectionTestUtils.setField(hedef, "random", orijinal);
        }
    }

    // ===================== getAccount / findAccount / getAllAccounts =====================

    @Test
    @DisplayName("WB-10 getAccount: orElseThrow → hesap yok dalı")
    void getAccount_yok() {
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount(OLMAYAN_HESAP));
    }

    @Test
    @DisplayName("WB-11 findAccount / getAllAccounts: var olan hesap döner, olmayan için boş Optional")
    void findAccount_ve_getAllAccounts() {
        String no = hesap(STANDARD, 0.0);
        assertTrue(accountService.findAccount(no).isPresent());
        assertFalse(accountService.findAccount(OLMAYAN_HESAP).isPresent());
        assertTrue(accountService.getAllAccounts().stream().anyMatch(a -> a.getAccountNumber().equals(no)));
    }

    // ===================== deposit =====================

    @Test
    @DisplayName("WB-12 deposit: amount == null → true dalı (kısa devre)")
    void deposit_tutarNull() {
        String no = hesap(STANDARD, 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, null));
    }

    @Test
    @DisplayName("WB-13 deposit: amount < 0 → true dalı")
    void deposit_tutarNegatif() {
        String no = hesap(STANDARD, 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, -1.0));
    }

    @Test
    @Tag("hata") // H-01 (R-2.2): koşul 'amount < 0', 'amount <= 0' olmalı
    @DisplayName("WB-14 deposit: amount == 0 → 'amount < 0' false olduğu için geçiyor, reddedilmeli")
    void deposit_tutarSifir() {
        String no = hesap(STANDARD, 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.0));
    }

    @Test
    @Tag("hata") // H-13 (R-2.2, G-4): NaN tüm karşılaştırmalarda false döndüğünden doğrulamalardan geçer
    @DisplayName("WB-15 deposit: amount = NaN → koşulların hepsi false, bakiye NaN olur; reddedilmeli")
    void deposit_tutarNaN() {
        String no = hesap(STANDARD, 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, Double.NaN));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("WB-16 deposit: requireActive → status != ACTIVE true dalı")
    void deposit_aktifDegil() {
        String no = hesap(STANDARD, 0.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 10.0));
    }

    @Test
    @DisplayName("WB-17 deposit: checkDepositLimit PREMIUM dalı, amount > 50000 true/false")
    void deposit_premiumLimitDali() {
        String no = hesap(PREMIUM, 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 50000.01));
        assertDoesNotThrow(() -> accountService.deposit(no, 50000.0));
    }

    @Test
    @DisplayName("WB-18 deposit: checkDepositLimit STANDARD dalı, amount > 10000 true/false")
    void deposit_standartLimitDali() {
        String no = hesap(STANDARD, 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 10000.01));
        assertDoesNotThrow(() -> accountService.deposit(no, 10000.0));
        assertEquals(10000.0, bakiye(no), TOLERANS);
    }

    // ===================== withdraw =====================

    @Test
    @DisplayName("WB-19 withdraw: amount == null / amount <= 0 dalları")
    void withdraw_tutarGecersiz() {
        String no = hesap(STANDARD, 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, null));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, 0.0));
    }

    @Test
    @DisplayName("WB-20 withdraw: ensureSufficientBalance amount >= bakiye true dalı (bakiyeden fazla)")
    void withdraw_yetersizBakiye() {
        String no = hesap(STANDARD, 100.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(no, 100.01));
    }

    @Test
    @Tag("hata") // H-02 (R-3.4): koşul 'amount >= bakiye', 'amount > bakiye' olmalı
    @DisplayName("WB-21 withdraw: amount == bakiye → '>=' yüzünden reddediliyor; kabul edilmeli")
    void withdraw_tamBakiyeSiniri() {
        String no = hesap(STANDARD, 100.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 100.0));
    }

    @Test
    @DisplayName("WB-23 withdraw: PREMIUM dalı, total >= 20000 false (19.999,99 kabul)")
    void withdraw_premiumLimitAlti() {
        String no = hesap(PREMIUM, 30000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 19999.99));
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 0.02));
    }

    @Test
    @Tag("hata") // H-03 (R-3.3): withdraw içinde requireActive çağrılmıyor
    @DisplayName("WB-26 withdraw: hesap durumu için dal yok → FROZEN hesaptan çekim reddedilmeli")
    void withdraw_durumKontroluYok() {
        String no = hesap(STANDARD, 100.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 10.0));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-03 + H-06 (R-3.3, R-7.2): bakiyeli hesap kapatılabildiği için CLOSED hesaptan para çekilebiliyor
    @DisplayName("WB-27 withdraw: bakiyesi kalmış CLOSED hesaptan çekim reddedilmeli")
    void withdraw_kapaliHesaptanCekim() {
        String no = hesap(STANDARD, 100.0);
        try {
            accountService.closeAccount(no);
        } catch (InvalidAccountStateException beklenen) {
            // Doğru davranışta (R-7.2) hesap kapanmaz; o zaman bu senaryo oluşamaz.
            return;
        }
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 50.0));
    }

    @Test
    @Tag("hata") // H-14 (§3, G-6): getDailyWithdrawalTotal tarih filtresi uygulamıyor, önceki günler de toplanıyor
    @DisplayName("WB-28 getDailyWithdrawalTotal: dünkü çekim bugünün limitine sayılmamalı")
    void withdraw_dunkuCekimBugunuEtkilememeli() {
        String no = hesap(STANDARD, 10000.0);
        accountService.withdraw(no, 4000.0);
        // Zamana bağlı kural: işlemin zaman damgası dün olarak ayarlanır (başlangıç durumu kontrol edilir)
        Transaction dunku = transactionRepository.findByAccountNumberOrderByTimestampDescIdDesc(no).get(0);
        dunku.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dunku);

        assertDoesNotThrow(() -> accountService.withdraw(no, 4000.0));
        assertEquals(2000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("WB-29 getDailyWithdrawalTotal: bugünkü başarılı çekimler toplanır (3000 + 2001 > 5000)")
    void withdraw_bugunkuCekimlerToplanir() {
        String no = hesap(STANDARD, 10000.0);
        accountService.withdraw(no, 3000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 2001.0));
    }

    // ===================== transfer =====================

    @Test
    @DisplayName("WB-30 transfer: amount == null / amount <= 0 dalları")
    void transfer_tutarGecersiz() {
        String a = hesap(STANDARD, 100.0);
        String b = hesap(STANDARD, 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(a, b, null));
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(a, b, -1.0));
    }

    @Test
    @DisplayName("WB-31 transfer: kaynak/hedef getAccount → bulunamadı dalları")
    void transfer_hesapYok() {
        String a = hesap(STANDARD, 100.0);
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer(OLMAYAN_HESAP, a, 1.0));
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer(a, OLMAYAN_HESAP, 1.0));
    }

    @Test
    @DisplayName("WB-32 transfer: validateTransferParties source != ACTIVE true dalı")
    void transfer_kaynakAktifDegil() {
        String a = hesap(STANDARD, 100.0);
        String b = hesap(STANDARD, 0.0);
        accountService.freezeAccount(a);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(a, b, 1.0));
    }

    @Test
    @Tag("hata") // H-05 (R-4.3): validateTransferParties yalnızca kaynağı kontrol ediyor, target parametresi kullanılmıyor
    @DisplayName("WB-33 transfer: validateTransferParties hedef durumu için dal yok → FROZEN hedef reddedilmeli")
    void transfer_hedefDurumuKontrolEdilmiyor() {
        String a = hesap(STANDARD, 100.0);
        String b = hesap(STANDARD, 0.0);
        accountService.freezeAccount(b);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(a, b, 10.0));
    }

    @Test
    @Tag("hata") // H-04 (R-4.4): fromAccount == toAccount için dal yok
    @DisplayName("WB-34 transfer: aynı hesap kontrolü için dal yok → reddedilmeli")
    void transfer_ayniHesapDaliYok() {
        String a = hesap(STANDARD, 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(a, a, 10.0));
    }

    @Test
    @DisplayName("WB-35 transfer: bakiye < amount true (red) ve false (başarılı) dalları")
    void transfer_bakiyeDallari() {
        String a = hesap(STANDARD, 100.0);
        String b = hesap(STANDARD, 0.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.transfer(a, b, 100.01));
        accountService.transfer(a, b, 100.0);
        assertEquals(0.0, bakiye(a), TOLERANS);
        assertEquals(100.0, bakiye(b), TOLERANS);
    }

    // ===================== freeze / unfreeze / close =====================

    @Test
    @DisplayName("WB-38 freezeAccount: status == CLOSED true (red) / false (FROZEN yapılır) dalları")
    void freeze_dallari() {
        String a = hesap(STANDARD, 0.0);
        accountService.freezeAccount(a);
        assertEquals(AccountStatus.FROZEN, accountService.getAccount(a).getStatus());
        String b = hesap(STANDARD, 0.0);
        accountService.closeAccount(b);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(b));
    }

    @Test
    @Tag("hata") // H-07 (R-5.1): koşul yalnızca CLOSED'u kontrol ediyor, 'status != ACTIVE' olmalı
    @DisplayName("WB-39 freezeAccount: FROZEN hesap için dal yok → tekrar dondurma reddedilmeli")
    void freeze_zatenDondurulmus() {
        String a = hesap(STANDARD, 0.0);
        accountService.freezeAccount(a);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(a));
    }

    @Test
    @DisplayName("WB-40 unfreezeAccount: status != FROZEN true (red) / false (ACTIVE yapılır) dalları")
    void unfreeze_dallari() {
        String a = hesap(STANDARD, 0.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(a));
        accountService.freezeAccount(a);
        accountService.unfreezeAccount(a);
        assertEquals(AccountStatus.ACTIVE, accountService.getAccount(a).getStatus());
    }

    @Test
    @DisplayName("WB-41 closeAccount: status == CLOSED true (red) / false (CLOSED yapılır) dalları")
    void close_dallari() {
        String a = hesap(STANDARD, 0.0);
        accountService.closeAccount(a);
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(a).getStatus());
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(a));
    }

    @Test
    @Tag("hata") // H-06 (R-7.2): closeAccount içinde bakiye == 0 kontrolü için dal yok
    @DisplayName("WB-42 closeAccount: bakiye kontrolü için dal yok → bakiyeli hesap kapatılmamalı")
    void close_bakiyeKontroluYok() {
        String a = hesap(STANDARD, 250.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(a));
        assertEquals(AccountStatus.ACTIVE, accountService.getAccount(a).getStatus());
    }

    // ===================== calculateInterest =====================

    @Test
    @DisplayName("WB-43 calculateInterest: requireActive false dalı (FROZEN) → reddedilir")
    void interest_aktifDegil() {
        String a = hesap(STANDARD, 1000.0);
        accountService.freezeAccount(a);
        assertThrows(InvalidAccountStateException.class, () -> accountService.calculateInterest(a));
    }

    @Test
    @Tag("hata") // H-10 (R-8.3): balance.longValue() ve tamsayı bölmesi kuruşları atıyor
    @DisplayName("WB-44 calculateInterest: tamsayı aritmetiği → 100,00 TL STANDARD için faiz 0,25 olmalı")
    void interest_tamsayiBolmesi() {
        String a = hesap(STANDARD, 100.0);
        accountService.calculateInterest(a);
        assertEquals(100.25, bakiye(a), TOLERANS);
    }

    // ===================== getTransactionHistory =====================

    @Test
    @DisplayName("WB-45 getTransactionHistory: hesap var/yok dalları")
    void history_dallari() {
        String a = hesap(STANDARD, 100.0);
        accountService.deposit(a, 5.0);
        List<Transaction> liste = accountService.getTransactionHistory(a);
        assertEquals(1, liste.size());
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory(OLMAYAN_HESAP));
    }
}
