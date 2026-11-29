package pharmatrack.dto;

import pharmatrack.entity.enums.OrderStatus;

public record OrderStatusRequest(OrderStatus status) {}
