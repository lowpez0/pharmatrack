package pharmatrack.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmatrack.entity.SalesTransaction;
import pharmatrack.entity.User;
import pharmatrack.repository.SalesTransactionRepository;
import pharmatrack.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import pharmatrack.dto.SaleDtos.HistoryPage;
import pharmatrack.dto.SaleDtos.HistoryRow;

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class SalesTransactionService {

    private final SalesTransactionRepository salesTransactionRepo;
    private final UserRepository userRepo;

    @Autowired
    public SalesTransactionService(SalesTransactionRepository salesTransactionRepo,
                                   UserRepository userRepo) {
        this.salesTransactionRepo = salesTransactionRepo;
        this.userRepo = userRepo;
    }

    public SalesTransaction createSalesTransaction(Integer userId, SalesTransaction transaction) {
        User user = userRepo.findById(userId)
                .orElseThrow(() ->
                        new EntityNotFoundException("User not found with ID: " + userId));

        validateAmount(transaction.getAmount());
        transaction.setUser(user);
        transaction.setPaymentMethod(normalizePaymentMethod(transaction.getPaymentMethod()));

        return salesTransactionRepo.save(transaction);
    }

    @Transactional(readOnly = true)
    public List<SalesTransaction> getAllSalesTransactionsByDateDesc() {
        return salesTransactionRepo.findAllByOrderByTransactionDtDesc();
    }

    @Transactional(readOnly = true)
    public List<SalesTransaction> getSalesTransactionsByUserId(Integer userId) {
        if (!userRepo.existsById(userId)) {
            throw new EntityNotFoundException("User not found with ID: " + userId);
        }

        return salesTransactionRepo.findByUser_UserIdOrderByTransactionDtDesc(userId);
    }

    @Transactional(readOnly = true)
    public SalesTransaction getSalesTransactionById(Integer transactionId) {
        return salesTransactionRepo.findById(transactionId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Sales Transaction not found"));
    }

    public SalesTransaction updateSalesTransaction(Integer transactionId, SalesTransaction updatedTransaction) {
        SalesTransaction existingTransaction = getSalesTransactionById(transactionId);

        validateAmount(updatedTransaction.getAmount());

        existingTransaction.setAmount(updatedTransaction.getAmount());
        existingTransaction.setPaymentMethod(normalizePaymentMethod(updatedTransaction.getPaymentMethod()));

        return salesTransactionRepo.save(existingTransaction);
    }

    @Transactional(readOnly = true)
    public HistoryPage getHistory(Integer userId, boolean includeTotals, String period, int page, int size) {
        LocalDateTime from = periodStart(period);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));

        Page<SalesTransaction> result = salesTransactionRepo.findHistory(userId, from, pageable);

        List<HistoryRow> rows = result.getContent().stream()
                .map(t -> new HistoryRow(
                        t.getTransactionId(),
                        t.getTransactionDt(),
                        t.getUser().getFullName(),
                        t.getAmount()))
                .toList();

        BigDecimal totalSales = null;
        Long itemsSold = null;
        if (includeTotals) {
            BigDecimal sum = salesTransactionRepo.sumAmount(userId, from);
            Long items = salesTransactionRepo.sumItemsSold(userId, from);
            totalSales = sum == null ? BigDecimal.ZERO : sum;
            itemsSold = items == null ? 0L : items;
        }

        return new HistoryPage(rows, result.getNumber(), result.getTotalPages(),
                result.getTotalElements(), totalSales, itemsSold);
    }

    private LocalDateTime periodStart(String period) {
        LocalDate today = LocalDate.now();
        String p = period == null ? "all" : period.toLowerCase();
        return switch (p) {
            case "today" -> today.atStartOfDay();
            case "week" -> today.minusDays(6).atStartOfDay();   // today + previous 6 days
            case "month" -> today.minusDays(29).atStartOfDay(); // today + previous 29 days
            default -> LocalDateTime.of(2000, 1, 1, 0, 0);      // "all"
        };
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() < 0) {
            throw new IllegalArgumentException("Invalid amount");
        }
    }

    private String normalizePaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            return null;
        }

        return paymentMethod.trim();
    }
}
