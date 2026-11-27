package pharmatrack.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pharmatrack.entity.MedicineOrderItem;

import java.util.List;

public interface MedicineOrderItemRepository extends JpaRepository<MedicineOrderItem, Integer> {

    List<MedicineOrderItem> findByMedicineOrder_OrderId(Integer orderId);

}
