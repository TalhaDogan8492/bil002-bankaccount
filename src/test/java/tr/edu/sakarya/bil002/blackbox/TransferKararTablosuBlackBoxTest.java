package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;

/**
 * Transfer karar tablosu (R-4.x). Koşullar: tutar > 0, iki hesap da mevcut, kaynak ACTIVE,
 * hedef ACTIVE, kaynak ≠ hedef, bakiye yeterli. Her kuralda reddedilen transferin iki bakiyeyi de
 * değiştirmediği (G-4, G-5) ayrıca doğrulanır.
 *
 * <p>KT-01, KT-02, KT-03 ve KT-05 AccountServiceBlackBoxTest içindedir.
 */
class TransferKararTablosuBlackBoxTest extends BlackBoxTestBase {

    @Test
    @Tag("hata") // H-05 (R-4.3)
    @DisplayName("KT-04 transfer: hedef CLOSED → reddedilir (409), kaynak bakiyesi değişmez — R-4.3, G-5")
    void transfer_hedefKapali_reddedilmeli() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        String hedef = kapaliHesapNo();
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 300.0));
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
        assertEquals(0.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-06 transfer: bakiye yetersiz → reddedilir (422), bakiyeler değişmez — R-4.5")
    void transfer_yetersizBakiye_reddedilmeli() {
        String kaynak = yeniHesapNo(STANDARD, 100.0);
        String hedef = yeniHesapNo(STANDARD, 0.0);
        assert422(() -> accountService.transfer(kaynak, hedef, 100.01));
        assertEquals(100.0, bakiye(kaynak), TOLERANS);
        assertEquals(0.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-07 transfer: bakiyenin tamamı transfer edilebilir — R-4.5")
    void transfer_tamBakiye_basarili() {
        String kaynak = yeniHesapNo(STANDARD, 100.0);
        String hedef = yeniHesapNo(STANDARD, 0.0);
        accountService.transfer(kaynak, hedef, 100.0);
        assertEquals(0.0, bakiye(kaynak), TOLERANS);
        assertEquals(100.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-08 transfer: hedef hesap yok → hesap bulunamadı (404), kaynak bakiyesi değişmez — R-4.2, G-5")
    void transfer_hedefYok_bulunamadi() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer(kaynak, OLMAYAN_HESAP, 300.0));
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
    }

    @Test
    @DisplayName("KT-09 transfer: kaynak hesap yok → hesap bulunamadı (404), hedef bakiyesi değişmez — R-4.2")
    void transfer_kaynakYok_bulunamadi() {
        String hedef = yeniHesapNo(STANDARD, 200.0);
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer(OLMAYAN_HESAP, hedef, 300.0));
        assertEquals(200.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-10 transfer: amount = 0 → reddedilir (400) — R-4.1")
    void transfer_sifirTutar_reddedilmeli() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        String hedef = yeniHesapNo(STANDARD, 200.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(kaynak, hedef, 0.0));
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
        assertEquals(200.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-11 transfer: negatif tutar → reddedilir (400), hedeften para çekilemez — R-4.1, G-4")
    void transfer_negatifTutar_reddedilmeli() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        String hedef = yeniHesapNo(STANDARD, 200.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(kaynak, hedef, -100.0));
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
        assertEquals(200.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-12 transfer: kaynak CLOSED → reddedilir (409) — R-4.3")
    void transfer_kaynakKapali_reddedilmeli() {
        String kaynak = kapaliHesapNo();
        String hedef = yeniHesapNo(STANDARD, 200.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 0.01));
        assertEquals(200.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-13 transfer: başarılı transferde her iki hesapta TRANSFER/SUCCESS kaydı oluşur — R-4.7, §6")
    void transfer_basarili_ikiHesaptaKayit() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        String hedef = yeniHesapNo(STANDARD, 200.0);
        accountService.transfer(kaynak, hedef, 300.0);

        List<Transaction> kaynakGecmis = gecmis(kaynak);
        List<Transaction> hedefGecmis = gecmis(hedef);
        assertEquals(1, kaynakGecmis.size());
        assertEquals(1, hedefGecmis.size());
        assertEquals(TransactionType.TRANSFER, kaynakGecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, kaynakGecmis.get(0).getStatus());
        assertEquals(TransactionType.TRANSFER, hedefGecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, hedefGecmis.get(0).getStatus());
    }

    @Test
    @DisplayName("KT-14 transfer: kayıtlarda balanceAfter ilgili hesabın yeni bakiyesidir — §6")
    void transfer_basarili_balanceAfterDogru() {
        String kaynak = yeniHesapNo(STANDARD, 1000.0);
        String hedef = yeniHesapNo(STANDARD, 200.0);
        accountService.transfer(kaynak, hedef, 300.0);
        assertEquals(700.0, gecmis(kaynak).get(0).getBalanceAfter(), TOLERANS);
        assertEquals(500.0, gecmis(hedef).get(0).getBalanceAfter(), TOLERANS);
    }

    @Test
    @DisplayName("KT-15 transfer: STANDARD hesaptan günlük çekim limitinden (5.000) büyük transfer yapılabilir — R-4.8")
    void transfer_gunlukLimittenBuyuk_basarili() {
        String kaynak = yeniHesapNo(STANDARD, 8000.0);
        String hedef = yeniHesapNo(STANDARD, 0.0);
        accountService.transfer(kaynak, hedef, 7000.0);
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
        assertEquals(7000.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("KT-16 transfer: toplam para korunur (kaynak + hedef sabit) — R-4.6, G-5")
    void transfer_toplamParaKorunur() {
        String kaynak = yeniHesapNo(PREMIUM, 1234.56);
        String hedef = yeniHesapNo(STANDARD, 65.44);
        accountService.transfer(kaynak, hedef, 234.56);
        double toplam = bakiye(kaynak) + bakiye(hedef);
        assertEquals(1300.0, toplam, TOLERANS);
        assertTrue(bakiye(kaynak) >= 0);
    }
}
