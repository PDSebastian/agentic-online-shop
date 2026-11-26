package ro.mycode.onlineshop.cart.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        Long productId,
        String name,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal lineTotal) {
}
