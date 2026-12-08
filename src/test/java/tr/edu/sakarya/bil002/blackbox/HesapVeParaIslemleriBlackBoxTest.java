package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;

/**
 * Hesap açma, para yatırma/çekme, faiz ve işlem geçmişi için EP + BVA testleri.
 * Kaynak: docs/GEREKSINIMLER.md §2, §3, §5.1–5.3, §5.8–5.10, §6.
 */
class HesapVeParaIslemleriBlackBoxTest extends BlackBoxTestBase {

    // ===================== EP — Hesap açma (R-1.x) =====================

    @Test
    @DisplayName("EP-06 createAccount: geçerli STANDARD hesap ACTIVE açılır, bakiye doğru — R-1.6")
    void createAccount_gecerliStandart_aktifOlusur() {
        Account hesap = accountService.createAccount("Ayse Yilmaz", STANDARD, 1000.0);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertEquals(1000.0, hesap.getBalance(), TOLERANS);
        assertEquals(STANDARD, hesap.getAccountType());
        assertEquals("Ayse Yilmaz", hesap.getOwnerName());
    }

    @Test
    @DisplayName("EP-07 createAccount: geçerli PREMIUM hesap ACTIVE açılır — R-1.2, R-1.6")
    void createAccount_gecerliPremium_aktifOlusur() {
        Account hesap = accountService.createAccount("Mehmet Kaya", PREMIUM, 0.0);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertEquals(PREMIUM, hesap.getAccountType());
    }

    @Test
    @DisplayName("EP-08 createAccount: hesap numarası 10 hane, yalnız rakam, ilk hane 0 değil, benzersiz — §2.1, R-1.5")
    void createAccount_hesapNumarasiFormati() {
        Set<String> numaralar = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            String no = yeniHesapNo(STANDARD, 0.0);
            assertTrue(no.matches("^[1-9][0-9]{9}$"), "Geçersiz hesap numarası formatı: " + no);
            numaralar.add(no);
        }
        assertEquals(50, numaralar.size(), "Aynı hesap numarası birden fazla kez üretildi");
    }

    @Test
    @DisplayName("EP-09 createAccount: ownerName null reddedilir (400) — R-1.1")
    void createAccount_nullAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, STANDARD, 0.0));
    }

    @Test
    @DisplayName("EP-10 createAccount: ownerName boş \"\" reddedilir (400) — R-1.1")
    void createAccount_bosAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("", STANDARD, 0.0));
    }

    @Test
    @DisplayName("EP-11 createAccount: ownerName yalnız boşluk reddedilir (400) — R-1.1")
    void createAccount_yalnizBoslukAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("   ", STANDARD, 0.0));
    }

    @Test
    @DisplayName("EP-12 createAccount: tanımsız hesap türü (GOLD) reddedilir (400) — R-1.2")
    void createAccount_gecersizTur_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "GOLD", 0.0));
    }

    @Test
    @DisplayName("EP-13 createAccount: küçük harf \"standard\" reddedilir (birebir eşleşme) — R-1.2")
    void createAccount_kucukHarfTur_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "standard", 0.0));
    }

    @Test
    @DisplayName("EP-14 createAccount: hesap türü null reddedilir (400) — R-1.2")
    void createAccount_nullTur_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", null, 0.0));
    }

    @Test
    @DisplayName("EP-15 createAccount: initialBalance null → bakiye 0.0 — R-1.3")
    void createAccount_nullBaslangicBakiye_sifirKabulEdilir() {
        Account hesap = accountService.createAccount("Ali", STANDARD, null);
        assertEquals(0.0, hesap.getBalance(), TOLERANS);
    }

    @Test
    @Tag("hata") // H-08 (R-1.4)
    @DisplayName("EP-16 createAccount: negatif initialBalance reddedilir (400) — R-1.4")
    void createAccount_negatifBaslangic_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", STANDARD, -0.01));
    }

    @Test
    @DisplayName("EP-17 createAccount: hesap açılışı için işlem kaydı oluşturulmaz — R-1.7, §6")
    void createAccount_islemKaydiOlusmaz() {
        String no = yeniHesapNo(STANDARD, 500.0);
        assertTrue(gecmis(no).isEmpty());
    }

    // ===================== EP — Para yatırma (R-2.x) =====================

    @Test
    @DisplayName("EP-18 deposit: başarılı yatırmada DEPOSIT/SUCCESS kaydı, balanceAfter = yeni bakiye — R-2.6")
    void deposit_basarili_successKaydiOlusur() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        accountService.deposit(no, 250.0);
        List<Transaction> liste = gecmis(no);
        assertEquals(1, liste.size());
        Transaction t = liste.get(0);
        assertEquals(TransactionType.DEPOSIT, t.getType());
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals(250.0, t.getAmount(), TOLERANS);
        assertEquals(1250.0, t.getBalanceAfter(), TOLERANS);
    }

    @Test
    @Tag("hata") // H-09 (R-2.7)
    @DisplayName("EP-19 deposit: reddedilen denemede DEPOSIT/FAILED kaydı, balanceAfter değişmemiş — R-2.7, §6")
    void deposit_reddedilen_failedKaydiOlusur() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, -5.0));
        List<Transaction> liste = gecmis(no);
        assertEquals(1, liste.size());
        assertEquals(TransactionType.DEPOSIT, liste.get(0).getType());
        assertEquals(TransactionStatus.FAILED, liste.get(0).getStatus());
        assertEquals(1000.0, liste.get(0).getBalanceAfter(), TOLERANS);
    }

    @Test
    @DisplayName("EP-20 deposit: olmayan hesap → hesap bulunamadı (404), kayıt oluşmaz — R-2.1")
    void deposit_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit(OLMAYAN_HESAP, 100.0));
    }

    // ===================== EP — Para çekme (R-3.x) =====================

    @Test
    @DisplayName("EP-21 withdraw: geçerli çekim bakiyeden düşülür, WITHDRAWAL/SUCCESS kaydı — R-3.6, R-3.7")
    void withdraw_gecerliMiktar_basarili() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        accountService.withdraw(no, 300.0);
        assertEquals(700.0, bakiye(no), TOLERANS);
        Transaction t = gecmis(no).get(0);
        assertEquals(TransactionType.WITHDRAWAL, t.getType());
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals(700.0, t.getBalanceAfter(), TOLERANS);
    }

    @Test
    @DisplayName("EP-22 withdraw: amount = 0 reddedilir (400) — R-3.2")
    void withdraw_sifirMiktar_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, 0.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-23 withdraw: negatif tutar reddedilir (400), bakiye artmaz — R-3.2, G-4")
    void withdraw_negatifMiktar_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, -100.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-03 (R-3.3)
    @DisplayName("EP-24 withdraw: FROZEN hesaptan çekim reddedilir (409) — R-3.3")
    void withdraw_dondurulmusHesap_reddedilmeli() {
        String no = dondurulmusHesapNo(1000.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 100.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-25 withdraw: CLOSED hesaptan çekim reddedilir — R-3.3")
    void withdraw_kapaliHesap_reddedilmeli() {
        // CLOSED hesabın bakiyesi her zaman 0 olduğundan istek hem durum (409) hem bakiye (422) kuralına takılır;
        // gereksinimler kontrol sırasını tanımlamadığı için yalnızca reddedilmesi ve durumun korunması doğrulanır.
        String no = kapaliHesapNo();
        assertThrows(RuntimeException.class, () -> accountService.withdraw(no, 10.0));
        assertEquals(AccountStatus.CLOSED, durum(no));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-26 withdraw: olmayan hesap → hesap bulunamadı (404) — R-3.1")
    void withdraw_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.withdraw(OLMAYAN_HESAP, 10.0));
    }

    @Test
    @Tag("hata") // H-09 (R-3.8)
    @DisplayName("EP-27 withdraw: reddedilen denemede WITHDRAWAL/FAILED kaydı, balanceAfter değişmemiş — R-3.8")
    void withdraw_reddedilen_failedKaydiOlusur() {
        String no = yeniHesapNo(STANDARD, 100.0);
        assert422(() -> accountService.withdraw(no, 150.0));
        List<Transaction> liste = gecmis(no);
        assertEquals(1, liste.size());
        assertEquals(TransactionType.WITHDRAWAL, liste.get(0).getType());
        assertEquals(TransactionStatus.FAILED, liste.get(0).getStatus());
        assertEquals(100.0, liste.get(0).getBalanceAfter(), TOLERANS);
    }

    // ===================== BVA — Yatırma limitleri (§3) =====================

    @Test
    @DisplayName("BVA-07 deposit: PREMIUM üst sınır tam 50.000,00 TL kabul edilir — R-2.4")
    void deposit_premiumMaksimum_50000TL() {
        String no = yeniHesapNo(PREMIUM, 0.0);
        assertDoesNotThrow(() -> accountService.deposit(no, 50000.0));
        assertEquals(50000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-08 deposit: PREMIUM 50.000,01 TL reddedilir (422) — R-2.4")
    void deposit_premiumMaksimumuAsan_50000_01TL() {
        String no = yeniHesapNo(PREMIUM, 0.0);
        assert422(() -> accountService.deposit(no, 50000.01));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-09 deposit: STANDARD sınırın hemen altı 9.999,99 TL kabul edilir — R-2.4")
    void deposit_standartSinirAlti_9999_99TL() {
        String no = yeniHesapNo(STANDARD, 0.0);
        assertDoesNotThrow(() -> accountService.deposit(no, 9999.99));
        assertEquals(9999.99, bakiye(no), TOLERANS);
    }

    // ===================== BVA — Günlük çekim limiti (§3, R-3.5) =====================

    @Test
    @DisplayName("BVA-10 withdraw: STANDARD günde tam 5.000,00 TL çekilebilir — §3")
    void withdraw_standartGunlukLimit_tam5000() {
        String no = yeniHesapNo(STANDARD, 10000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 5000.0));
        assertEquals(5000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-11 withdraw: STANDARD tek seferde 5.000,01 TL reddedilir (422) — R-3.5")
    void withdraw_standartGunlukLimit_tekSeferdeAsan() {
        String no = yeniHesapNo(STANDARD, 10000.0);
        assert422(() -> accountService.withdraw(no, 5000.01));
        assertEquals(10000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-12 withdraw: STANDARD 3.000 + 2.000 = 5.000 (toplam tam limit) kabul edilir — §3")
    void withdraw_standartGunlukLimit_kumulatifTamLimit() {
        String no = yeniHesapNo(STANDARD, 10000.0);
        accountService.withdraw(no, 3000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 2000.0));
        assertEquals(5000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-13 withdraw: STANDARD 5.000 çekildikten sonra 0,01 TL reddedilir (422) — R-3.5")
    void withdraw_standartGunlukLimit_kumulatifAsan() {
        String no = yeniHesapNo(STANDARD, 10000.0);
        accountService.withdraw(no, 5000.0);
        assert422(() -> accountService.withdraw(no, 0.01));
        assertEquals(5000.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-11 (§3, R-3.5)
    @DisplayName("BVA-14 withdraw: PREMIUM günde tam 20.000,00 TL çekilebilir — §3")
    void withdraw_premiumGunlukLimit_tam20000() {
        String no = yeniHesapNo(PREMIUM, 30000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 20000.0));
        assertEquals(10000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-15 withdraw: PREMIUM 20.000,01 TL reddedilir (422) — R-3.5")
    void withdraw_premiumGunlukLimit_asan() {
        String no = yeniHesapNo(PREMIUM, 30000.0);
        assert422(() -> accountService.withdraw(no, 20000.01));
        assertEquals(30000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-16 withdraw: başarısız (FAILED) çekim denemeleri günlük limite sayılmaz — §3, §6")
    void withdraw_basarisizDenemeLimiteSayilmaz() {
        String no = yeniHesapNo(STANDARD, 10000.0);
        assert422(() -> accountService.withdraw(no, 6000.0));
        assertDoesNotThrow(() -> accountService.withdraw(no, 5000.0));
        assertEquals(5000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-17 withdraw: transferler günlük çekim limitine dahil edilmez — R-4.8")
    void withdraw_transferGunlukLimiteSayilmaz() {
        String no = yeniHesapNo(STANDARD, 20000.0);
        String hedef = yeniHesapNo(STANDARD, 0.0);
        accountService.transfer(no, hedef, 6000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 5000.0));
        assertEquals(9000.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-02 (R-3.4)
    @DisplayName("BVA-18 withdraw: 0,01 TL bakiyeden 0,01 TL çekilebilir (en küçük birim) — G-1, R-3.4")
    void withdraw_birKurusBakiye_tamamiCekilir() {
        String no = yeniHesapNo(STANDARD, 0.01);
        assertDoesNotThrow(() -> accountService.withdraw(no, 0.01));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    // ===================== EP — Faiz (R-8.x, §5.8 örnek tablosu) =====================

    @Test
    @Tag("hata") // H-10 (R-8.3)
    @DisplayName("EP-28 interest: STANDARD 1.000,00 → faiz 2,50, yeni bakiye 1.002,50 — R-8.2, R-8.4")
    void interest_standart1000() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        accountService.calculateInterest(no);
        assertEquals(1002.50, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-10 (R-8.3)
    @DisplayName("EP-29 interest: PREMIUM 1.000,00 → faiz 4,17 (yuvarlama), yeni bakiye 1.004,17 — R-8.3")
    void interest_premium1000() {
        String no = yeniHesapNo(PREMIUM, 1000.0);
        accountService.calculateInterest(no);
        assertEquals(1004.17, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-30 interest: STANDARD 12.000,00 → yeni bakiye 12.030,00 — §5.8 örnek")
    void interest_standart12000() {
        String no = yeniHesapNo(STANDARD, 12000.0);
        accountService.calculateInterest(no);
        assertEquals(12030.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-10 (R-8.3)
    @DisplayName("EP-31 interest: PREMIUM 2.500,50 → faiz 10,42, yeni bakiye 2.510,92 — §5.8 örnek")
    void interest_premium2500_50() {
        String no = yeniHesapNo(PREMIUM, 2500.50);
        accountService.calculateInterest(no);
        assertEquals(2510.92, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-32 interest: STANDARD 0,00 → faiz 0,00, bakiye 0,00 — §5.8 örnek")
    void interest_sifirBakiye() {
        String no = yeniHesapNo(STANDARD, 0.0);
        accountService.calculateInterest(no);
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-10 (R-8.3, R-8.5)
    @DisplayName("EP-33 interest: INTEREST/SUCCESS kaydı, amount = faiz tutarı — R-8.5")
    void interest_islemKaydi() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        accountService.calculateInterest(no);
        Transaction t = gecmis(no).get(0);
        assertEquals(TransactionType.INTEREST, t.getType());
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals(2.50, t.getAmount(), TOLERANS);
        assertEquals(1002.50, t.getBalanceAfter(), TOLERANS);
    }

    @Test
    @DisplayName("EP-34 interest: FROZEN hesaba faiz uygulanmaz (409) — R-8.1")
    void interest_dondurulmusHesap_reddedilmeli() {
        String no = dondurulmusHesapNo(1000.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.calculateInterest(no));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-35 interest: CLOSED hesaba faiz uygulanmaz (409) — R-8.1")
    void interest_kapaliHesap_reddedilmeli() {
        String no = kapaliHesapNo();
        assertThrows(InvalidAccountStateException.class, () -> accountService.calculateInterest(no));
    }

    // ===================== EP — İşlem geçmişi ve sorgulama (R-9.x, R-10.x) =====================

    @Test
    @DisplayName("EP-36 history: en yeni işlem ilk sırada (azalan) — R-9.3")
    void history_enYeniIslemIlkSirada() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        accountService.deposit(no, 100.0);
        accountService.withdraw(no, 50.0);
        accountService.calculateInterest(no);
        List<Transaction> liste = gecmis(no);
        assertEquals(3, liste.size());
        assertEquals(TransactionType.INTEREST, liste.get(0).getType());
        assertEquals(TransactionType.WITHDRAWAL, liste.get(1).getType());
        assertEquals(TransactionType.DEPOSIT, liste.get(2).getType());
    }

    @Test
    @Tag("hata") // H-09 (R-9.2, R-3.8)
    @DisplayName("EP-37 history: SUCCESS ve FAILED işlemlerin hepsi döner — R-9.2")
    void history_basariliVeBasarisizHepsiDoner() {
        String no = yeniHesapNo(STANDARD, 100.0);
        accountService.deposit(no, 50.0);
        assert422(() -> accountService.withdraw(no, 1000.0));
        List<Transaction> liste = gecmis(no);
        assertEquals(2, liste.size());
        assertTrue(liste.stream().anyMatch(t -> t.getStatus() == TransactionStatus.FAILED));
        assertTrue(liste.stream().anyMatch(t -> t.getStatus() == TransactionStatus.SUCCESS));
    }

    @Test
    @DisplayName("EP-38 history: CLOSED hesabın geçmişi sorgulanabilir — R-9.4, §4.3")
    void history_kapaliHesapSorgulanabilir() {
        // Kurulum bakiyeyi sıfırlamak için çekime dayanmaz (bkz. H-02); 0 bakiyeli hesaba faiz uygulanır.
        String no = yeniHesapNo(STANDARD, 0.0);
        accountService.calculateInterest(no);
        accountService.closeAccount(no);
        assertFalse(gecmis(no).isEmpty());
    }

    @Test
    @DisplayName("EP-39 history: olmayan hesap → hesap bulunamadı (404) — R-9.1")
    void history_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory(OLMAYAN_HESAP));
    }

    @Test
    @DisplayName("EP-40 getAccount: olmayan hesap → hesap bulunamadı (404) — R-10.2")
    void getAccount_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount(OLMAYAN_HESAP));
    }
}
