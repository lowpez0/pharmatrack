
package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import pharmatrack.entity.Medicine;
import pharmatrack.service.MedicineService;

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
}
