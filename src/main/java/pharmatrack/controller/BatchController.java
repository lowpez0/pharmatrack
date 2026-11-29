package pharmatrack.controller;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pharmatrack.entity.Batch;
import pharmatrack.service.BatchService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/medicines/{medicineId}/batches")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    // Retrieves all batches belonging to a medicine
    @GetMapping
    public ResponseEntity<?> getBatches(@PathVariable Integer medicineId) {
        try {
            List<Batch> batches = batchService.getAllBatchesByMedicineId(medicineId);

            List<Map<String, Object>> response = batches.stream()
                    .map(batch -> Map.<String, Object>of(
                            "batchId", batch.getBatchId(),
                            "batchNumber", batch.getBatchNumber(),
                            "quantityReceived", batch.getQuantityReceived(),
                            "quantityRemaining", batch.getQuantityRemaining(),
                            "supplier", batch.getSupplier(),
                            "expiryDate", batch.getExpiryDate(),
                            "dateReceived", batch.getDateReceived()
                    ))
                    .toList();

            return ResponseEntity.ok(response);

        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // Adds a new batch
    @PostMapping
    public ResponseEntity<?> addBatch(
            @PathVariable Integer medicineId,
            @RequestBody Batch batch) {
        try {
            Batch savedBatch = batchService.saveBatch(medicineId, batch);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "message", "Batch successfully added",
                            "batchId", savedBatch.getBatchId()
                    ));

        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // Updates an existing batch
    @PutMapping("/{batchId}")
    public ResponseEntity<?> updateBatch(
            @PathVariable Integer medicineId,
            @PathVariable Integer batchId,
            @RequestBody Batch batch) {
        try {
            Batch updatedBatch = batchService.updateBatch(medicineId, batchId, batch);

            return ResponseEntity.ok(Map.of(
                    "message", "Batch successfully updated",
                    "batchId", updatedBatch.getBatchId()
            ));

        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // Deletes a batch
    @DeleteMapping("/{batchId}")
    public ResponseEntity<?> deleteBatch(
            @PathVariable Integer medicineId,
            @PathVariable Integer batchId) {
        try {
            batchService.deleteBatch(medicineId, batchId);

            return ResponseEntity.ok(Map.of(
                    "message", "Batch successfully deleted"
            ));

        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}