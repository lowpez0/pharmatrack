package pharmatrack.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmatrack.entity.Medicine;
import pharmatrack.entity.SalesTransaction;
import pharmatrack.entity.TransactionItem;
import pharmatrack.repository.MedicineRepository;
import pharmatrack.repository.SalesTransactionRepository;
import pharmatrack.repository.TransactionItemRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class TransactionItemService {

    private final TransactionItemRepository transactionItemRepo;
    private final SalesTransactionRepository salesTransactionRepo;
    private final MedicineRepository medicineRepo;

    @Autowired
    public TransactionItemService(TransactionItemRepository transactionItemRepo,
                                  SalesTransactionRepository salesTransactionRepo,
                                  MedicineRepository medicineRepo) {
        this.transactionItemRepo = transactionItemRepo;
        this.salesTransactionRepo = salesTransactionRepo;
        this.medicineRepo = medicineRepo;
    }

    public TransactionItem createTransactionItem(Integer transactionId,
                                                  Integer medicineId,
                                                  TransactionItem item) {
        SalesTransaction transaction = salesTransactionRepo.findById(transactionId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Sales Transaction not found"));

        Medicine medicine = medicineRepo.findById(medicineId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Medicine not found"));

        validateItem(item);
        item.setSalesTransaction(transaction);
        item.setMedicine(medicine);

        return transactionItemRepo.save(item);
    }

    @Transactional(readOnly = true)
    public List<TransactionItem> getTransactionItemsByTransactionId(Integer transactionId) {
        if (!salesTransactionRepo.existsById(transactionId)) {
            throw new EntityNotFoundException("Sales Transaction not found");
        }

        return transactionItemRepo.findBySalesTransaction_TransactionId(transactionId);
    }

    @Transactional(readOnly = true)
    public TransactionItem getTransactionItemById(Integer transactionItemId) {
        return transactionItemRepo.findById(transactionItemId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Transaction Item not found"));
    }

    public TransactionItem updateTransactionItem(Integer transactionItemId, TransactionItem updatedItem) {
        TransactionItem existingItem = getTransactionItemById(transactionItemId);

        validateItem(updatedItem);

        existingItem.setQuantity(updatedItem.getQuantity());
        existingItem.setUnitPrice(updatedItem.getUnitPrice());

        return transactionItemRepo.save(existingItem);
    }

    public void deleteTransactionItem(Integer transactionItemId) {
        transactionItemRepo.delete(getTransactionItemById(transactionItemId));
    }

    private void validateItem(TransactionItem item) {
        if (item.getQuantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        BigDecimal unitPrice = item.getUnitPrice();
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Invalid unit price");
        }
    }
}
