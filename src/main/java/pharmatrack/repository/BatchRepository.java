package pharmatrack.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pharmatrack.entity.Batch;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface BatchRepository extends JpaRepository<Batch, Integer> {

    List<Batch> findByMedicine_MedicineIdOrderByExpiryDateAsc(
            Integer medicineId
    );

    List<Batch> findByMedicine_MedicineIdAndQuantityRemainingGreaterThanAndExpiryDateGreaterThanEqualOrderByExpiryDateAsc(
            Integer medicineId,
            int quantity,
            LocalDate date
    );

    /** Rows of [medicineId, sellable quantity] for the given medicines. */
    @Query("""
            SELECT b.medicine.medicineId, SUM(b.quantityRemaining)
            FROM Batch b
            WHERE b.medicine.medicineId IN :medicineIds
              AND b.quantityRemaining > 0
              AND b.expiryDate >= :today
            GROUP BY b.medicine.medicineId
            """)
    List<Object[]> sumSellableStockByMedicineIds(@Param("medicineIds") Collection<Integer> medicineIds,
                                                 @Param("today") LocalDate today);

    /** Sellable batches, earliest expiry first, locked so two sales can't take the same stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM Batch b
            WHERE b.medicine.medicineId = :medicineId
              AND b.quantityRemaining > 0
              AND b.expiryDate >= :today
            ORDER BY b.expiryDate ASC, b.batchId ASC
            """)
    List<Batch> findSellableBatchesForUpdate(@Param("medicineId") Integer medicineId,
                                             @Param("today") LocalDate today);

    /** Batches with stock left that expire on or before the cutoff (expired ones too), soonest first. */
    @Query("""
            SELECT b FROM Batch b JOIN FETCH b.medicine
            WHERE b.quantityRemaining > 0
              AND b.expiryDate <= :cutoff
            ORDER BY b.expiryDate ASC, b.batchId ASC
            """)
    List<Batch> findInStockExpiringBy(@Param("cutoff") LocalDate cutoff);
}