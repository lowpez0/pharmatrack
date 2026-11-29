package pharmatrack.service;


import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pharmatrack.entity.MedicineOrder;
import pharmatrack.repository.MedicineOrderRepository;
import org.springframework.transaction.annotation.Transactional;
import pharmatrack.dto.OrderRequest;
import pharmatrack.entity.MedicineOrderItem;
import pharmatrack.entity.enums.OrderStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import java.util.List;

@Service
@Transactional
public class MedicineOrderService {

    private final MedicineOrderRepository medicineOrderRepo;
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");

    @Autowired
    public MedicineOrderService(MedicineOrderRepository medicineOrderRepo) {
        this.medicineOrderRepo = medicineOrderRepo;
    }

    public MedicineOrder createMedicineOrder(MedicineOrder medicineOrder) {
        if(medicineOrder.getSupplier().isEmpty()) {
            throw new IllegalArgumentException("Supplier cannot be blank");
        }

        return medicineOrderRepo.save(medicineOrder);
    }

    @Transactional(readOnly = true)
    public List<MedicineOrder> getAllMedicineOrderByDateOrderedDesc() {
        return medicineOrderRepo.findAllByOrderByDateOrderedDescOrderIdDesc();
    }

    @Transactional(readOnly = true)
    public MedicineOrder getMedicineOrderById(Integer medicineOrderId) {
        return medicineOrderRepo.findById(medicineOrderId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Medicine Order not found"));
    }

    public void deleteMedicineOrder(Integer medicineOrder) {
        medicineOrderRepo.delete(getMedicineOrderById(medicineOrder));
    }

    public MedicineOrder updateMedicineOrder(Integer medicineOrderId, MedicineOrder updatedMedicineOrder) {
        MedicineOrder existingOrder = getMedicineOrderById(medicineOrderId);

        existingOrder.setSupplier(updatedMedicineOrder.getSupplier());
        existingOrder.setDateOrdered(updatedMedicineOrder.getDateOrdered());
        existingOrder.setDateReceived(updatedMedicineOrder.getDateReceived());
        existingOrder.setOrderStatus(updatedMedicineOrder.getOrderStatus());

        return medicineOrderRepo.save(existingOrder);
    }


    public MedicineOrder createOrderWithItems(OrderRequest request) {
        if (request == null || request.supplier() == null || request.supplier().isBlank()) {
            throw new IllegalArgumentException("Supplier cannot be blank");
        }
        String supplier = request.supplier().trim();
        if (supplier.length() > 100) {
            throw new IllegalArgumentException("Supplier must be 100 characters or fewer");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("Add at least one order item");
        }

        MedicineOrder order = new MedicineOrder();
        order.setSupplier(supplier);
        order.setDateOrdered(LocalDate.now());
        order.setOrderStatus(OrderStatus.PENDING);

        BigDecimal total = BigDecimal.ZERO;
        for (OrderRequest.OrderItemRequest itemRequest : request.items()) {
            if (itemRequest == null || itemRequest.itemDetails() == null || itemRequest.itemDetails().isBlank()) {
                throw new IllegalArgumentException("Item details cannot be blank");
            }
            if (itemRequest.itemQuantity() <= 0) {
                throw new IllegalArgumentException("Item quantity must be greater than zero");
            }
            BigDecimal price = itemRequest.itemPrice();
            if (price == null || price.signum() < 0) {
                throw new IllegalArgumentException("Invalid item price");
            }
            price = price.setScale(2, RoundingMode.HALF_UP);
            if (price.compareTo(MAX_AMOUNT) > 0) {
                throw new IllegalArgumentException("Item price is too large");
            }

            MedicineOrderItem item = new MedicineOrderItem();
            item.setItemDetails(itemRequest.itemDetails().trim());
            item.setItemQuantity(itemRequest.itemQuantity());
            item.setItemPrice(price);
            order.addItem(item);

            total = total.add(price);
        }

        if (total.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Total amount is too large");
        }
        order.setTotalAmount(total);

        return medicineOrderRepo.save(order);
    }

    public MedicineOrder updateOrderStatus(Integer orderId, OrderStatus newStatus) {
        MedicineOrder order = getMedicineOrderById(orderId);

        if (newStatus == null) {
            throw new IllegalArgumentException("Status is required");
        }
        if (order.getOrderStatus() == newStatus) {
            return order;
        }
        // Remove this check if you want to allow changing received/cancelled orders
        if (order.getOrderStatus() != OrderStatus.PENDING) {
            throw new IllegalArgumentException("Only pending orders can be updated");
        }

        order.setOrderStatus(newStatus);
        order.setDateReceived(newStatus == OrderStatus.RECEIVED ? LocalDate.now() : null);

        return medicineOrderRepo.save(order);
    }


}
