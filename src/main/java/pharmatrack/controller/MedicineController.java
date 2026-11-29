
package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import pharmatrack.entity.Medicine;
import pharmatrack.service.MedicineService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.Map;

@Controller
@RequestMapping("/admin/medicines")
public class MedicineController {

    private final MedicineService medicineService;

    public MedicineController(MedicineService medicineService) {
        this.medicineService = medicineService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("medicines", medicineService.getAllMedicines());
        model.addAttribute("medicine", new Medicine());

        return "admin/medicines/medicines";
    }

    @PostMapping
    public String addMedicine(
            @ModelAttribute("medicine") Medicine medicine,
            Model model) {

        try {
            medicineService.createMedicine(medicine);
            return "redirect:/admin/medicines";

        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("medicines", medicineService.getAllMedicines());

            return "admin/medicines/medicines";
        }
    }

    @PutMapping("/{medicineId:\\d+}")
    @ResponseBody
    public ResponseEntity<?> updateMedicine(
            @PathVariable Integer medicineId,
            @RequestBody Medicine medicine) {
        try {
            Medicine updated = medicineService.updateMedicine(medicineId, medicine);
            return ResponseEntity.ok(Map.of(
                    "medicineId", updated.getMedicineId(),
                    "genericMedicineName", updated.getGenericMedicineName(),
                    "medicineBrand", updated.getMedicineBrand(),
                    "dosageForm", updated.getDosageForm(),
                    "strength", updated.getStrength(),
                    "category", updated.getCategory(),
                    "sellingPrice", updated.getSellingPrice(),
                    "minStockLevel", updated.getMinStockLevel()));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{medicineId:\\d+}")
    @ResponseBody
    public ResponseEntity<Map<String, String>> deleteMedicine(@PathVariable Integer medicineId) {
        try {
            medicineService.deleteMedicine(medicineId);
            return ResponseEntity.ok(Map.of("message", "Medicine deleted"));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
