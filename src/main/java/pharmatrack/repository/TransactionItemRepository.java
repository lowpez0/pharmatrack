package pharmatrack.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pharmatrack.entity.TransactionItem;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionItemRepository extends JpaRepository<TransactionItem, Integer> {

    List<TransactionItem> findBySalesTransaction_TransactionId(Integer transactionId);

    /** Rows of [medicineId, peso sales] since the given time, best sellers first. */
    @Query("""
            select i.medicine.medicineId, sum(i.quantity * i.unitPrice)
            from TransactionItem i
            where i.salesTransaction.transactionDt >= :from
            group by i.medicine.medicineId
            order by sum(i.quantity * i.unitPrice) desc, i.medicine.medicineId
            """)
    List<Object[]> findTopSellingMedicines(@Param("from") LocalDateTime from, Pageable pageable);

}
