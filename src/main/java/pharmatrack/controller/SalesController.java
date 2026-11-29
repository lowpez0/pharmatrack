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

    @GetMapping("/admin/sales")
    public String adminSales(Model model) {
        model.addAttribute("transactions", salesService.getAllSalesTransactionsByDateDesc());
        return "staff/sales/sales";
    }

    @GetMapping("/staff/sales")
    public String staffSales(Model model) {
        model.addAttribute("transactions", salesService.getAllSalesTransactionsByDateDesc());
        return "staff/sales/sales";
    }
}
