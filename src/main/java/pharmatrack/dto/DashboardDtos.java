package pharmatrack.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    /** Stock figures, shown to every user. */
    public record StockSummary(long totalUnits,
                               List<LowStockRow> lowStock,
                               List<ExpiryRow> expiring) {
    }

    public record LowStockRow(String medicine, String detail, int stock, int minimum) {
    }

    public record ExpiryRow(String medicine, String batchNumber, int quantity,
                            LocalDate expiryDate, boolean expired) {
    }

    /** Sales figures, loaded for admins only. */
    public record SalesSummary(BigDecimal monthlyRevenue,
                               long monthlySales,
                               BigDecimal weeklyTotal,
                               List<DaySales> week,
                               List<TopSeller> topSellers) {
    }

    /** barPercent is the bar's height compared with the best day of the week (0 to 100). */
    public record DaySales(LocalDate date, BigDecimal total, int barPercent) {
    }

    public record TopSeller(String medicine, String detail, BigDecimal sales) {
    }
}