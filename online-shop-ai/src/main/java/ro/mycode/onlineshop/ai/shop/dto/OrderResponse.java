package ro.mycode.onlineshop.ai.shop.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String status,
        BigDecimal total,
        Instant createdAt,
        String customerEmail,
        List<OrderItemResponse> items) {
}
