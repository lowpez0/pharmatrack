package pharmatrack.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pharmatrack.entity.Medicine;

import java.time.LocalDate;
import java.util.List;

public interface MedicineRepository extends JpaRepository<Medicine, Integer> {

    List<Medicine> findByCategoryIgnoreCase(String category);

    List<Medicine> findByGenericMedicineNameStartingWithIgnoreCaseOrMedicineBrandStartingWithIgnoreCase(
            String genericMedicineName,
            String medicineBrand
    );

    boolean existsByGenericMedicineNameAndMedicineBrandAndDosageFormAndStrength(
            String genericMedicineName,
            String medicineBrand,
            String dosageForm,
            String strength
    );

    boolean existsByGenericMedicineNameAndMedicineBrandAndDosageFormAndStrengthAndMedicineIdNot(
            String genericMedicineName,
            String medicineBrand,
            String dosageForm,
            String strength,
            Integer medicineId);

    // Medicines that have a price and at least one non-expired batch with stock left.
    // :q is a non-null string; an empty string means "no search filter".
    String AVAILABLE_FOR_SALE = """
            WHERE m.sellingPrice IS NOT NULL
              AND (:q = ''
                   OR LOWER(m.genericMedicineName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(m.medicineBrand) LIKE LOWER(CONCAT('%', :q, '%')))
              AND EXISTS (SELECT b.batchId FROM Batch b
                          WHERE b.medicine = m
                            AND b.quantityRemaining > 0
                            AND b.expiryDate >= :today)
            """;

    @Query(value = "SELECT m FROM Medicine m " + AVAILABLE_FOR_SALE,
            countQuery = "SELECT COUNT(m) FROM Medicine m " + AVAILABLE_FOR_SALE)
    Page<Medicine> findAvailableForSale(@Param("q") String q,
                                        @Param("today") LocalDate today,
                                        Pageable pageable);
}