package pharmatrack.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class SaleDtos {

    private SaleDtos() {
    }

    public record MedicineCard(Integer medicineId,
                               String genericName,
                               String strength,
                               String brand,
                               BigDecimal price,
                               int stock) {
    }

    public record MedicinePage(List<MedicineCard> content,
                               int page,
                               int totalPages,
                               long totalElements) {
    }

    public record CheckoutLine(Integer medicineId, int quantity) {
    }

    public record CheckoutRequest(List<CheckoutLine> items, BigDecimal amountPaid) {
    }

    public record ReceiptLine(String name,
                              int quantity,
                              BigDecimal unitPrice,
                              BigDecimal lineTotal) {
    }

    public record Receipt(int transactionId,
                          LocalDateTime date,
                          String staffName,
                          List<ReceiptLine> items,
                          BigDecimal total,
                          BigDecimal amountPaid,
                          BigDecimal change) {
    }

    public record StaffInfo(String username, String fullName) {
    }

    public record HistoryRow(int transactionId,
                             LocalDateTime date,
                             String employeeName,
                             BigDecimal amount) {
    }

    public record HistoryPage(List<HistoryRow> content,
                              int page,
                              int totalPages,
                              long totalElements,   // = total transactions for the period
                              BigDecimal totalSales, // null for employees
                              Long itemsSold) {      // null for employees
    }
}