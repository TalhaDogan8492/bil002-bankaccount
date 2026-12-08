package tr.edu.sakarya.bil002.dto;

/**
 * Hesap özeti (TDD ile eklenen özellik): GET /api/accounts/{accountNumber}/summary yanıtı.
 *
 * @param accountNumber    hesap numarası
 * @param totalDeposited   başarılı para yatırma işlemlerinin toplamı
 * @param totalWithdrawn   başarılı para çekme işlemlerinin toplamı
 * @param transactionCount işlem geçmişindeki tüm kayıtların sayısı
 */
public record AccountSummary(String accountNumber, double totalDeposited, double totalWithdrawn,
                             int transactionCount) {
}
