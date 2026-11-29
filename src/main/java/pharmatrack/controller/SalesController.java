package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import pharmatrack.service.SalesTransactionService;

@Controller
public class SalesController {
    private final SalesTransactionService salesService;

    public SalesController(SalesTransactionService salesService) {
        this.salesService = salesService;
    }

    @GetMapping("/sales")
    public String adminSales(Model model) {
        model.addAttribute("transactions", salesService.getAllSalesTransactionsByDateDesc());
        return "staff/sales/sales";
    }

    @GetMapping("/admin/sales")
    public String staffSales(Model model) {
        model.addAttribute("transactions", salesService.getAllSalesTransactionsByDateDesc());
        return "admin/sales/sales";
    }

    @GetMapping("/sales/history")
    public String salesHistory() {
        return "admin/sales/history";
    }
}
