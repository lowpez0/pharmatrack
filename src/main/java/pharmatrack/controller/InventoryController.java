package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import pharmatrack.entity.Batch;
import pharmatrack.service.BatchService;
import pharmatrack.service.MedicineService;

@Controller
@RequestMapping("/admin/inventory")
public class InventoryController {
    private final BatchService batchService;
    private final MedicineService medicineService;

    public InventoryController(BatchService batchService, MedicineService medicineService) {
        this.batchService = batchService;
        this.medicineService = medicineService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("medicines", medicineService.getAllMedicines());
        return "admin/inventory/inventory";
    }

    @GetMapping("/add")
    public String addForm(Model model) {
        model.addAttribute("batch", new Batch());
        model.addAttribute("medicines", medicineService.getAllMedicines());
        return "admin/inventory/add-inventory";
    }


}
