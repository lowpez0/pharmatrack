
package pharmatrack.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pharmatrack.entity.Batch;
import pharmatrack.entity.Medicine;
import pharmatrack.repository.BatchRepository;
import pharmatrack.repository.MedicineRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BatchService {

    private final BatchRepository batchRepository;
    private final MedicineRepository medicineRepository;

    @Autowired
    public BatchService(BatchRepository batchRepository, MedicineRepository medicineRepository) {
        this.batchRepository = batchRepository;
        this.medicineRepository = medicineRepository;
    }

    //returns list of batch that have stock greater than 0
    public List<Batch> getBatchesByMedicineId(Integer medicineId) {
        return batchRepository
                .findByMedicine_MedicineIdAndQuantityRemainingGreaterThanAndExpiryDateGreaterThanEqualOrderByExpiryDateAsc(
                        medicineId, 0, LocalDate.now());
    }

    // Returns all batches belonging to a medicine for admin viewing
    public List<Batch> getAllBatchesByMedicineId(Integer medicineId) {

        if (!medicineRepository.existsById(medicineId)) {
            throw new EntityNotFoundException("Medicine not found");
        }

        return batchRepository
                .findByMedicine_MedicineIdOrderByExpiryDateAsc(medicineId);
    }

    @Transactional
    public Batch saveBatch(Integer medicineId, Batch batch) {

        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Medicine not found"));

        if (batch.getBatchNumber() == null ||
                batch.getBatchNumber().isBlank()) {
            throw new IllegalArgumentException(
                    "Batch number is required");
        }

        if (batch.getSupplier() == null ||
                batch.getSupplier().isBlank()) {
            throw new IllegalArgumentException(
                    "Supplier is required");
        }

        if (batch.getQuantityReceived() <= 0) {
            throw new IllegalArgumentException(
                    "Received quantity must be greater than zero");
        }

        if (batch.getExpiryDate() == null ||
                batch.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Expiry date cannot be in the past");
        }

        if (batch.getDateReceived() == null ||
                batch.getDateReceived().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Date received cannot be in the future");
        }

        if (batch.getExpiryDate().isBefore(batch.getDateReceived())) {
            throw new IllegalArgumentException(
                    "Expiry date cannot be before the date received");
        }

        batch.setBatchNumber(batch.getBatchNumber().trim());
        batch.setSupplier(batch.getSupplier().trim());
        batch.setQuantityRemaining(batch.getQuantityReceived());
        batch.setMedicine(medicine);

        medicine.addBatch(batch);

        return batchRepository.save(batch);
    }

    // deducts stock using FEFO
    @Transactional
    public void deductStock(Integer medicineId, int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        List<Batch> batches = batchRepository
                .findByMedicine_MedicineIdAndQuantityRemainingGreaterThanAndExpiryDateGreaterThanEqualOrderByExpiryDateAsc(
                        medicineId, 0, LocalDate.now());

        int remainingToDeduct = quantity;

        for (Batch batch : batches) {

            int available = batch.getQuantityRemaining();

            int deduction = Math.min(available, remainingToDeduct);

            batch.setQuantityRemaining(available - deduction);

            remainingToDeduct -= deduction;

            if (remainingToDeduct == 0) {
                break;
            }
        }
        if (remainingToDeduct > 0) {
            throw new IllegalStateException(
                    "Insufficient stock for medicine ID: " + medicineId);
        }
    }

    @Transactional
    public Batch updateBatch(Integer medicineId, Integer batchId, Batch updatedBatch) {
        Batch existingBatch = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch not found"));

        // Make sure the batch belongs to the medicine in the URL.
        if (!existingBatch.getMedicine().getMedicineId().equals(medicineId)) {
            throw new EntityNotFoundException("Batch not found for this medicine");
        }

        validateBatch(updatedBatch);

        // Calculate how many units have already been deducted.
        int quantitySold = existingBatch.getQuantityReceived()
                - existingBatch.getQuantityRemaining();

        int newQuantityReceived = updatedBatch.getQuantityReceived();

        if (newQuantityReceived < quantitySold) {
            throw new IllegalArgumentException(
                    "Received quantity cannot be less than the quantity already deducted");
        }

        existingBatch.setBatchNumber(updatedBatch.getBatchNumber().trim());
        existingBatch.setSupplier(updatedBatch.getSupplier().trim());
        existingBatch.setExpiryDate(updatedBatch.getExpiryDate());
        existingBatch.setDateReceived(updatedBatch.getDateReceived());

        existingBatch.setQuantityReceived(newQuantityReceived);
        existingBatch.setQuantityRemaining(newQuantityReceived - quantitySold);

        return existingBatch;
    }

    @Transactional
    public void deleteBatch(Integer medicineId, Integer batchId) {
        Batch existingBatch = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch not found"));

        if (!existingBatch.getMedicine().getMedicineId().equals(medicineId)) {
            throw new EntityNotFoundException("Batch not found for this medicine");
        }

        // Prevent deleting batches that have already had stock deducted.
        if (existingBatch.getQuantityReceived() != existingBatch.getQuantityRemaining()) {
            throw new IllegalArgumentException(
                    "This batch cannot be deleted because some of its stock has already been deducted");
        }

        batchRepository.delete(existingBatch);
    }

    private void validateBatch(Batch batch) {
        if (batch.getBatchNumber() == null || batch.getBatchNumber().isBlank()) {
            throw new IllegalArgumentException("Batch number is required");
        }

        if (batch.getSupplier() == null || batch.getSupplier().isBlank()) {
            throw new IllegalArgumentException("Supplier is required");
        }

        if (batch.getQuantityReceived() <= 0) {
            throw new IllegalArgumentException("Received quantity must be greater than zero");
        }

        if (batch.getExpiryDate() == null || batch.getDateReceived() == null) {
            throw new IllegalArgumentException("Expiry date and date received are required");
        }

        if (batch.getDateReceived().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date received cannot be in the future");
        }

        if (batch.getExpiryDate().isBefore(batch.getDateReceived())) {
            throw new IllegalArgumentException("Expiry date cannot be before date received");
        }
    }


}
