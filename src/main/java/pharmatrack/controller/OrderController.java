package pharmatrack.controller;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import pharmatrack.dto.OrderRequest;
import pharmatrack.dto.OrderStatusRequest;
import pharmatrack.entity.MedicineOrder;
import pharmatrack.service.MedicineOrderItemService;
import pharmatrack.service.MedicineOrderService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/orders")
public class OrderController {

    private final MedicineOrderService orderService;
    private final MedicineOrderItemService orderItemService;

    public OrderController(MedicineOrderService orderService,
                           MedicineOrderItemService orderItemService) {
        this.orderService = orderService;
        this.orderItemService = orderItemService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("orders", orderService.getAllMedicineOrderByDateOrderedDesc());
        return "admin/orders/orders";
    }

    @PostMapping
    @ResponseBody
    public ResponseEntity<?> createOrder(@RequestBody OrderRequest request) {
        try {
            MedicineOrder order = orderService.createOrderWithItems(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "message", "Order successfully added",
                    "orderId", order.getOrderId()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{orderId:\\d+}/items")
    @ResponseBody
    public ResponseEntity<?> getOrderItems(@PathVariable Integer orderId) {
        try {
            List<Map<String, Object>> response = orderItemService
                    .getMedicineOrderItemsByOrderId(orderId).stream()
                    .map(item -> Map.<String, Object>of(
                            "itemId", item.getItemId(),
                            "itemDetails", item.getItemDetails(),
                            "itemQuantity", item.getItemQuantity(),
                            "itemPrice", item.getItemPrice()))
                    .toList();
            return ResponseEntity.ok(response);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{orderId:\\d+}/status")
    @ResponseBody
    public ResponseEntity<?> updateOrderStatus(@PathVariable Integer orderId,
                                               @RequestBody OrderStatusRequest request) {
        try {
            MedicineOrder order = orderService.updateOrderStatus(orderId, request.status());

            Map<String, Object> body = new HashMap<>();
            body.put("orderId", order.getOrderId());
            body.put("orderStatus", order.getOrderStatus().name());
            body.put("dateReceived", order.getDateReceived()); // null unless received
            return ResponseEntity.ok(body);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}