package ro.mycode.onlineshop.orders.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import ro.mycode.onlineshop.orders.model.OrderStatus;

public record OrderResponse(
        Long id,
        OrderStatus status,
        BigDecimal total,
        Instant createdAt,
        String customerEmail,
        List<OrderItemResponse> items) {
}
