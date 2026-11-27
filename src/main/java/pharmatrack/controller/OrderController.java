package pharmatrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import pharmatrack.service.MedicineOrderService;

@Controller
@RequestMapping("/admin/orders")
public class OrderController {
    private final MedicineOrderService orderService;

    public OrderController(MedicineOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("orders", orderService.getAllMedicineOrderByDateOrderedDesc());
        return "admin/orders/orders";
    }
}
