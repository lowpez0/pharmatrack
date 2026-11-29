package pharmatrack.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmatrack.dto.SaleDtos.CheckoutLine;
import pharmatrack.dto.SaleDtos.CheckoutRequest;
import pharmatrack.dto.SaleDtos.MedicineCard;
import pharmatrack.dto.SaleDtos.MedicinePage;
import pharmatrack.dto.SaleDtos.Receipt;
import pharmatrack.dto.SaleDtos.ReceiptLine;
import pharmatrack.entity.Batch;
import pharmatrack.entity.Medicine;
import pharmatrack.entity.SalesTransaction;
import pharmatrack.entity.TransactionItem;
import pharmatrack.entity.User;
import pharmatrack.entity.enums.AccountStatus;
import pharmatrack.repository.BatchRepository;
import pharmatrack.repository.MedicineRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class SalesCheckoutService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final String PAYMENT_METHOD = "Cash";

    private final MedicineRepository medicineRepo;
    private final BatchRepository batchRepo;
    private final UserService userService;
    private final SalesTransactionService salesTransactionService;
    private final TransactionItemService transactionItemService;

    @Autowired
    public SalesCheckoutService(MedicineRepository medicineRepo,
                                BatchRepository batchRepo,
                                UserService userService,
                                SalesTransactionService salesTransactionService,
                                TransactionItemService transactionItemService) {
        this.medicineRepo = medicineRepo;
        this.batchRepo = batchRepo;
        this.userService = userService;
        this.salesTransactionService = salesTransactionService;
        this.transactionItemService = transactionItemService;
    }

    @Transactional(readOnly = true)
    public MedicinePage searchAvailableMedicines(String keyword, int page, int size) {
        String q = keyword == null ? "" : keyword.trim();
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("genericMedicineName", "medicineBrand", "strength"));

        LocalDate today = LocalDate.now();
        Page<Medicine> result = medicineRepo.findAvailableForSale(q, today, pageable);

        List<Integer> ids = result.getContent().stream().map(Medicine::getMedicineId).toList();
        Map<Integer, Integer> stock = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : batchRepo.sumSellableStockByMedicineIds(ids, today)) {
                stock.put((Integer) row[0], ((Number) row[1]).intValue());
            }
        }

        List<MedicineCard> cards = result.getContent().stream()
                .map(m -> new MedicineCard(
                        m.getMedicineId(),
                        m.getGenericMedicineName(),
                        m.getStrength(),
                        m.getMedicineBrand(),
                        m.getSellingPrice(),
                        stock.getOrDefault(m.getMedicineId(), 0)))
                .toList();

        return new MedicinePage(cards, result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }

    /**
     * Records a sale as one database transaction: prices come from the database, stock is
     * deducted earliest-expiry-first, and any failure rolls everything back.
     */
    public Receipt checkout(String username, CheckoutRequest request) {
        User staff = userService.getUserByUsername(username);
        if (staff.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("This staff account is inactive.");
        }

        Map<Integer, Integer> quantities = mergeLines(request);

        List<PricedLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Integer, Integer> entry : quantities.entrySet()) {
            Medicine medicine = medicineRepo.findById(entry.getKey())
                    .orElseThrow(() -> new EntityNotFoundException("Medicine not found"));
            if (medicine.getSellingPrice() == null) {
                throw new IllegalArgumentException(label(medicine) + " has no selling price.");
            }
            BigDecimal lineTotal = medicine.getSellingPrice().multiply(BigDecimal.valueOf(entry.getValue()));
            lines.add(new PricedLine(medicine, entry.getValue(), lineTotal));
            total = total.add(lineTotal);
        }

        BigDecimal amountPaid = request.amountPaid();
        if (amountPaid == null || amountPaid.signum() < 0) {
            throw new IllegalArgumentException("Enter the amount paid.");
        }
        if (amountPaid.compareTo(total) < 0) {
            throw new IllegalArgumentException("Amount paid is less than the total.");
        }

        SalesTransaction transaction = new SalesTransaction();
        transaction.setAmount(total);
        transaction.setPaymentMethod(PAYMENT_METHOD);
        transaction = salesTransactionService.createSalesTransaction(staff.getUserId(), transaction);

        List<ReceiptLine> receiptLines = new ArrayList<>();
        for (PricedLine line : lines) {
            Medicine medicine = line.medicine();
            deductStock(medicine, line.quantity());

            TransactionItem item = new TransactionItem();
            item.setQuantity(line.quantity());
            item.setUnitPrice(medicine.getSellingPrice());
            transactionItemService.createTransactionItem(
                    transaction.getTransactionId(), medicine.getMedicineId(), item);

            receiptLines.add(new ReceiptLine(
                    label(medicine), line.quantity(), medicine.getSellingPrice(), line.lineTotal()));
        }

        return new Receipt(
                transaction.getTransactionId(),
                transaction.getTransactionDt(),
                staff.getFullName(),
                receiptLines,
                total,
                amountPaid,
                amountPaid.subtract(total));
    }

    private Map<Integer, Integer> mergeLines(CheckoutRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("The order is empty.");
        }
        Map<Integer, Integer> merged = new LinkedHashMap<>();
        for (CheckoutLine line : request.items()) {
            if (line == null || line.medicineId() == null || line.quantity() <= 0) {
                throw new IllegalArgumentException("Invalid item in the order.");
            }
            merged.merge(line.medicineId(), line.quantity(), Integer::sum);
        }
        return merged;
    }

    private void deductStock(Medicine medicine, int quantity) {
        int remaining = quantity;
        for (Batch batch : batchRepo.findSellableBatchesForUpdate(medicine.getMedicineId(), LocalDate.now())) {
            if (remaining == 0) {
                break;
            }
            int take = Math.min(batch.getQuantityRemaining(), remaining);
            batch.setQuantityRemaining(batch.getQuantityRemaining() - take);
            remaining -= take;
        }
        if (remaining > 0) {
            throw new IllegalStateException("Not enough stock for " + label(medicine) + ".");
        }
    }

    private String label(Medicine medicine) {
        return medicine.getGenericMedicineName() + " " + medicine.getStrength()
                + " (" + medicine.getMedicineBrand() + ")";
    }

    private record PricedLine(Medicine medicine, int quantity, BigDecimal lineTotal) {
    }
}