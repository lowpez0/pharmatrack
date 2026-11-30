package pharmatrack.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmatrack.dto.DashboardDtos.DaySales;
import pharmatrack.dto.DashboardDtos.ExpiryRow;
import pharmatrack.dto.DashboardDtos.LowStockRow;
import pharmatrack.dto.DashboardDtos.SalesSummary;
import pharmatrack.dto.DashboardDtos.StockSummary;
import pharmatrack.dto.DashboardDtos.TopSeller;
import pharmatrack.entity.Medicine;
import pharmatrack.entity.SalesTransaction;
import pharmatrack.repository.BatchRepository;
import pharmatrack.repository.MedicineRepository;
import pharmatrack.repository.SalesTransactionRepository;
import pharmatrack.repository.TransactionItemRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int EXPIRY_WARNING_DAYS = 30;
    private static final int TOP_SELLER_COUNT = 5;

    private final MedicineRepository medicineRepo;
    private final BatchRepository batchRepo;
    private final SalesTransactionRepository salesTransactionRepo;
    private final TransactionItemRepository transactionItemRepo;

    @Autowired
    public DashboardService(MedicineRepository medicineRepo,
                            BatchRepository batchRepo,
                            SalesTransactionRepository salesTransactionRepo,
                            TransactionItemRepository transactionItemRepo) {
        this.medicineRepo = medicineRepo;
        this.batchRepo = batchRepo;
        this.salesTransactionRepo = salesTransactionRepo;
        this.transactionItemRepo = transactionItemRepo;
    }

    /* ---------- Stock (everyone) ---------- */

    public StockSummary getStockSummary() {
        LocalDate today = LocalDate.now();
        List<Medicine> medicines = medicineRepo.findAll();
        Map<Integer, Integer> stock = sellableStock(medicines, today);

        long totalUnits = stock.values().stream().mapToLong(Integer::longValue).sum();

        // At or below the minimum level, emptiest first
        List<LowStockRow> lowStock = medicines.stream()
                .map(m -> new LowStockRow(
                        name(m),
                        detail(m),
                        stock.getOrDefault(m.getMedicineId(), 0),
                        m.getMinStockLevel()))
                .filter(row -> row.stock() <= row.minimum())
                .sorted(Comparator.comparingInt(LowStockRow::stock)
                        .thenComparing(LowStockRow::medicine))
                .toList();

        // Batches with stock left that have expired or will expire soon
        List<ExpiryRow> expiring = batchRepo
                .findInStockExpiringBy(today.plusDays(EXPIRY_WARNING_DAYS))
                .stream()
                .map(b -> new ExpiryRow(
                        name(b.getMedicine()),
                        b.getBatchNumber(),
                        b.getQuantityRemaining(),
                        b.getExpiryDate(),
                        b.getExpiryDate().isBefore(today)))
                .toList();

        return new StockSummary(totalUnits, lowStock, expiring);
    }

    /* ---------- Sales (admins) ---------- */

    public SalesSummary getSalesSummary() {
        LocalDate today = LocalDate.now();
        // Same "month" as the sales history: today and the 29 days before it
        LocalDateTime monthStart = today.minusDays(29).atStartOfDay();

        BigDecimal revenue = salesTransactionRepo.sumAmount(null, monthStart);
        long sales = salesTransactionRepo.countByTransactionDtGreaterThanEqual(monthStart);

        List<DaySales> week = lastSevenDays(today);
        BigDecimal weeklyTotal = week.stream()
                .map(DaySales::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new SalesSummary(
                revenue == null ? BigDecimal.ZERO : revenue,
                sales,
                weeklyTotal,
                week,
                topSellers(monthStart));
    }

    /** One entry per day, oldest first, including days without any sales. */
    private List<DaySales> lastSevenDays(LocalDate today) {
        LocalDate firstDay = today.minusDays(6);

        Map<LocalDate, BigDecimal> totals = salesTransactionRepo
                .findByTransactionDtGreaterThanEqual(firstDay.atStartOfDay())
                .stream()
                .collect(Collectors.groupingBy(
                        t -> t.getTransactionDt().toLocalDate(),
                        Collectors.reducing(BigDecimal.ZERO, SalesTransaction::getAmount, BigDecimal::add)));

        List<LocalDate> days = firstDay.datesUntil(today.plusDays(1)).toList();

        BigDecimal best = days.stream()
                .map(day -> totals.getOrDefault(day, BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::max);

        return days.stream()
                .map(day -> {
                    BigDecimal total = totals.getOrDefault(day, BigDecimal.ZERO);
                    return new DaySales(day, total, percentOf(total, best));
                })
                .toList();
    }

    private int percentOf(BigDecimal total, BigDecimal best) {
        if (total.signum() <= 0) {
            return 0;
        }
        int percent = total.multiply(BigDecimal.valueOf(100))
                .divide(best, 0, RoundingMode.HALF_UP)
                .intValue();
        return Math.max(percent, 1); // a small day still shows a sliver
    }

    /** Best sellers since the given time, ranked by peso sales. */
    private List<TopSeller> topSellers(LocalDateTime from) {
        List<Object[]> rows = transactionItemRepo
                .findTopSellingMedicines(from, PageRequest.of(0, TOP_SELLER_COUNT));

        List<Integer> ids = rows.stream().map(row -> (Integer) row[0]).toList();

        Map<Integer, Medicine> medicines = medicineRepo.findAllById(ids).stream()
                .collect(Collectors.toMap(Medicine::getMedicineId, Function.identity()));

        List<TopSeller> result = new ArrayList<>();
        for (Object[] row : rows) { // keeps the query's ranking
            Medicine medicine = medicines.get((Integer) row[0]);
            result.add(new TopSeller(name(medicine), detail(medicine), (BigDecimal) row[1]));
        }
        return result;
    }

    /* ---------- Helpers ---------- */

    private Map<Integer, Integer> sellableStock(List<Medicine> medicines, LocalDate today) {
        if (medicines.isEmpty()) {
            return Map.of();
        }
        List<Integer> ids = medicines.stream().map(Medicine::getMedicineId).toList();

        // Expired batches are not counted
        return batchRepo.sumSellableStockByMedicineIds(ids, today).stream()
                .collect(Collectors.toMap(
                        row -> (Integer) row[0],
                        row -> ((Number) row[1]).intValue()));
    }

    private String name(Medicine medicine) {
        return medicine.getGenericMedicineName() + " " + medicine.getStrength();
    }

    private String detail(Medicine medicine) {
        return medicine.getMedicineBrand() + " · " + medicine.getDosageForm();
    }
}