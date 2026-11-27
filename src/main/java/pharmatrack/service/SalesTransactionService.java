package pharmatrack.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmatrack.entity.SalesTransaction;
import pharmatrack.entity.User;
import pharmatrack.repository.SalesTransactionRepository;
import pharmatrack.repository.UserRepository;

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

    public void deleteSalesTransaction(Integer transactionId) {
        salesTransactionRepo.delete(getSalesTransactionById(transactionId));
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
