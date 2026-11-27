package pharmatrack.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmatrack.entity.MedicineOrder;
import pharmatrack.entity.MedicineOrderItem;
import pharmatrack.repository.MedicineOrderItemRepository;
import pharmatrack.repository.MedicineOrderRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class MedicineOrderItemService {

    private final MedicineOrderItemRepository medicineOrderItemRepo;
    private final MedicineOrderRepository medicineOrderRepo;

    @Autowired
    public MedicineOrderItemService(MedicineOrderItemRepository medicineOrderItemRepo,
                                    MedicineOrderRepository medicineOrderRepo) {
        this.medicineOrderItemRepo = medicineOrderItemRepo;
        this.medicineOrderRepo = medicineOrderRepo;
    }

    public MedicineOrderItem createMedicineOrderItem(Integer orderId, MedicineOrderItem item) {
        MedicineOrder order = medicineOrderRepo.findById(orderId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Medicine Order not found"));

        validateItem(item);
        item.setMedicineOrder(order);

        return medicineOrderItemRepo.save(item);
    }

    @Transactional(readOnly = true)
    public List<MedicineOrderItem> getMedicineOrderItemsByOrderId(Integer orderId) {
        if (!medicineOrderRepo.existsById(orderId)) {
            throw new EntityNotFoundException("Medicine Order not found");
        }

        return medicineOrderItemRepo.findByMedicineOrder_OrderId(orderId);
    }

    @Transactional(readOnly = true)
    public MedicineOrderItem getMedicineOrderItemById(Integer itemId) {
        return medicineOrderItemRepo.findById(itemId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Medicine Order Item not found"));
    }

    public MedicineOrderItem updateMedicineOrderItem(Integer itemId, MedicineOrderItem updatedItem) {
        MedicineOrderItem existingItem = getMedicineOrderItemById(itemId);

        validateItem(updatedItem);

        existingItem.setItemDetails(updatedItem.getItemDetails().trim());
        existingItem.setItemQuantity(updatedItem.getItemQuantity());
        existingItem.setItemPrice(updatedItem.getItemPrice());

        return medicineOrderItemRepo.save(existingItem);
    }

    public void deleteMedicineOrderItem(Integer itemId) {
        medicineOrderItemRepo.delete(getMedicineOrderItemById(itemId));
    }

    private void validateItem(MedicineOrderItem item) {
        if (item.getItemDetails() == null || item.getItemDetails().isBlank()) {
            throw new IllegalArgumentException("Item details cannot be blank");
        }

        if (item.getItemQuantity() <= 0) {
            throw new IllegalArgumentException("Item quantity must be greater than zero");
        }

        BigDecimal itemPrice = item.getItemPrice();
        if (itemPrice == null || itemPrice.signum() < 0) {
            throw new IllegalArgumentException("Invalid item price");
        }
    }
}
