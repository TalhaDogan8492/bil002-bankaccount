package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.AccountStatus;

/**
 * Durum geçiş testleri — Gereksinimler §4.2 tablosunun tüm satırları (ST-01 … ST-11).
 * ST-01, ST-03, ST-06, ST-07 ve ST-10 AccountServiceBlackBoxTest içindedir; burada kalan
 * satırlar ve geçişlerin yan etkileri (§6: kayıt oluşmaz) test edilir.
 */
class DurumGecisBlackBoxTest extends BlackBoxTestBase {

    @Test
    @DisplayName("ST-02 ACTIVE --unfreeze--> reddedilir (409), ACTIVE kalır — §4.2, R-6.1")
    void aktifHesap_unfreeze_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 100.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        assertEquals(AccountStatus.ACTIVE, durum(no));
    }

    @Test
    @Tag("hata") // H-06 (R-7.2)
    @DisplayName("ST-04 ACTIVE --close [bakiye≠0]--> reddedilir (409), ACTIVE kalır — §4.2, R-7.2")
    void aktifHesap_bakiyeliKapatma_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 100.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.ACTIVE, durum(no));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata") // H-06 (R-7.2)
    @DisplayName("ST-04b ACTIVE --close [bakiye=0,01]--> reddedilir (BVA: 1 kuruş bile olsa) — R-7.2")
    void aktifHesap_birKurusBakiyeliKapatma_reddedilmeli() {
        String no = yeniHesapNo(STANDARD, 0.01);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.ACTIVE, durum(no));
    }

    @Test
    @Tag("hata") // H-07 (R-5.1)
    @DisplayName("ST-05 FROZEN --freeze--> reddedilir (409), FROZEN kalır — §4.2, R-5.1")
    void dondurulmusHesap_freeze_reddedilmeli() {
        String no = dondurulmusHesapNo(100.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
        assertEquals(AccountStatus.FROZEN, durum(no));
    }

    @Test
    @Tag("hata") // H-06 (R-7.2)
    @DisplayName("ST-08 FROZEN --close [bakiye≠0]--> reddedilir (409), FROZEN kalır — §4.2, R-7.2")
    void dondurulmusHesap_bakiyeliKapatma_reddedilmeli() {
        String no = dondurulmusHesapNo(100.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.FROZEN, durum(no));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("ST-09 CLOSED --freeze--> reddedilir (409), CLOSED kalır — §4.2, R-5.1")
    void kapaliHesap_freeze_reddedilmeli() {
        String no = kapaliHesapNo();
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @DisplayName("ST-11 CLOSED --close--> reddedilir (409, zaten kapalı) — §4.2, R-7.1")
    void kapaliHesap_tekrarKapatma_reddedilmeli() {
        String no = kapaliHesapNo();
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @DisplayName("ST-12 Yol: ACTIVE → FROZEN → ACTIVE → FROZEN → CLOSED — §4.1")
    void tamYasamDongusu() {
        String no = yeniHesapNo(STANDARD, 0.0);
        accountService.freezeAccount(no);
        accountService.unfreezeAccount(no);
        assertEquals(AccountStatus.ACTIVE, durum(no));
        accountService.freezeAccount(no);
        accountService.closeAccount(no);
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @DisplayName("ST-13 Dondurma / çözme / kapatma işlem kaydı oluşturmaz — §6")
    void durumDegisiklikleri_islemKaydiOlusturmaz() {
        String no = yeniHesapNo(STANDARD, 0.0);
        accountService.freezeAccount(no);
        accountService.unfreezeAccount(no);
        accountService.closeAccount(no);
        assertTrue(gecmis(no).isEmpty());
    }

    @Test
    @DisplayName("ST-14 Olmayan hesapta freeze/unfreeze/close → hesap bulunamadı (404) — §7")
    void olmayanHesap_durumIslemleri_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.freezeAccount(OLMAYAN_HESAP));
        assertThrows(AccountNotFoundException.class, () -> accountService.unfreezeAccount(OLMAYAN_HESAP));
        assertThrows(AccountNotFoundException.class, () -> accountService.closeAccount(OLMAYAN_HESAP));
    }
}
