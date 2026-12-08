package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.AccountStatus;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmıştır.
 * Kaynak kodu okumadan, girdi/çıktı davranışı test edilir.
 * Şablondaki 20 temel senaryo; ayrıntılı tablolar diğer *BlackBoxTest sınıflarındadır.
 */
class AccountServiceBlackBoxTest extends BlackBoxTestBase {

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    @Test
    @DisplayName("EP-01 deposit: geçerli tutar (0 < amount <= limit, ACTIVE) kabul edilir — R-2.5")
    void deposit_gecerliMiktar_basarili() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        accountService.deposit(no, 500.0);
        assertEquals(1500.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-01 (R-2.2)
    @DisplayName("EP-02 deposit: amount = 0 geçersiz sınıf, reddedilir — R-2.2")
    void deposit_sifirMiktar_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-03 deposit: negatif tutar geçersiz sınıf, reddedilir — R-2.2")
    void deposit_negatifMiktar_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, -100.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-04 deposit: FROZEN hesaba yatırma reddedilir (409) — R-2.3")
    void deposit_dondurulmusHesap_reddedilmeli() {
        String no = dondurulmusHesapNo(1000.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 100.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-05 deposit: CLOSED hesaba yatırma reddedilir (409) — R-2.3")
    void deposit_kapaliHesap_reddedilmeli() {
        String no = kapaliHesapNo();
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 100.0));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Test
    @Tag("hata") // H-01 (R-2.2)
    @DisplayName("BVA-01 deposit: alt sınır 0,00 TL reddedilir — R-2.2")
    void deposit_sifirTL_sinirDegeri() {
        String no = yeniHesapNo(STANDARD, 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.0));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-02 deposit: alt sınırın hemen üstü 0,01 TL kabul edilir — G-1, R-2.2")
    void deposit_birKurus_minimumGecerli() {
        String no = yeniHesapNo(STANDARD, 0.0);
        accountService.deposit(no, 0.01);
        assertEquals(0.01, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-03 deposit: STANDARD üst sınır tam 10.000,00 TL kabul edilir — R-2.4, §3")
    void deposit_standartMaksimum_10000TL() {
        String no = yeniHesapNo(STANDARD, 0.0);
        assertDoesNotThrow(() -> accountService.deposit(no, 10000.0));
        assertEquals(10000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-04 deposit: STANDARD üst sınırın üstü 10.000,01 TL reddedilir (422) — R-2.4, §3")
    void deposit_standartMaksimumuAsan_10000_01TL() {
        String no = yeniHesapNo(STANDARD, 0.0);
        assert422(() -> accountService.deposit(no, 10000.01));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-02 (R-3.4)
    @DisplayName("BVA-05 withdraw: bakiyenin tamamı çekilebilir, bakiye 0 olur — R-3.4")
    void withdraw_tamBakiye_cekilebilmeli() {
        String no = yeniHesapNo(STANDARD, 500.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 500.0));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-06 withdraw: bakiyeden 1 kuruş fazlası reddedilir (422) — R-3.4")
    void withdraw_bakiyedenFazla_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 500.0);
        assert422(() -> accountService.withdraw(no, 500.01));
        assertEquals(500.0, bakiye(no), TOLERANS);
    }

    // ===================== DURUM GEÇİŞ TESTLERİ =====================

    @Test
    @DisplayName("ST-01 ACTIVE --freeze--> FROZEN, bakiye değişmez — §4.2, R-5.2")
    void hesap_aktiftenDonduruldu() {
        String no = yeniHesapNo(STANDARD, 750.0);
        accountService.freezeAccount(no);
        assertEquals(AccountStatus.FROZEN, durum(no));
        assertEquals(750.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("ST-06 FROZEN --unfreeze--> ACTIVE, bakiye değişmez — §4.2, R-6.2")
    void hesap_donduruldutanAktife() {
        String no = dondurulmusHesapNo(750.0);
        accountService.unfreezeAccount(no);
        assertEquals(AccountStatus.ACTIVE, durum(no));
        assertEquals(750.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("ST-03 ACTIVE --close [bakiye=0]--> CLOSED — §4.2, R-7.3")
    void hesap_aktiftenKapali() {
        String no = yeniHesapNo(STANDARD, 0.0);
        accountService.closeAccount(no);
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @DisplayName("ST-10 CLOSED --unfreeze--> reddedilir, CLOSED kalır — §4.2, R-7.4")
    void hesap_kapaliHesapYenidenAcilamaz() {
        String no = kapaliHesapNo();
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @DisplayName("ST-07 FROZEN --close [bakiye=0]--> CLOSED — §4.2, R-7.1")
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        String no = dondurulmusHesapNo(0.0);
        accountService.closeAccount(no);
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    @Test
    @DisplayName("KT-01 transfer: kaynak ACTIVE, hedef ACTIVE, farklı hesap, bakiye yeterli → başarılı — R-4.6")
    void transfer_ikisiDeAktif_basarili() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        String hedef = yeniHesapNo(STANDARD, 200.0);
        accountService.transfer(kaynak, hedef, 300.0);
        assertEquals(700.0, bakiye(kaynak), TOLERANS);
        assertEquals(500.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-02 transfer: kaynak FROZEN → reddedilir (409), iki bakiye de değişmez — R-4.3, G-5")
    void transfer_kaynakDondurulmus_reddedilmeli() {
        String kaynak = dondurulmusHesapNo(1000.0);
        String hedef = yeniHesapNo(STANDARD, 200.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 300.0));
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
        assertEquals(200.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @Tag("hata") // H-05 (R-4.3)
    @DisplayName("KT-03 transfer: hedef FROZEN → reddedilir (409), iki bakiye de değişmez — R-4.3, G-5")
    void transfer_hedefDondurulmus_reddedilmeli() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        String hedef = dondurulmusHesapNo(200.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 300.0));
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
        assertEquals(200.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @Tag("hata") // H-04 (R-4.4)
    @DisplayName("KT-05 transfer: kaynak = hedef → reddedilir (400), bakiye değişmez — R-4.4")
    void transfer_ayniHesap_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(no, no, 300.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }
}
