package pharmatrack.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderRequest(String supplier, List<OrderItemRequest> items) {
    public record OrderItemRequest(String itemDetails, int itemQuantity, BigDecimal itemPrice) {}
}