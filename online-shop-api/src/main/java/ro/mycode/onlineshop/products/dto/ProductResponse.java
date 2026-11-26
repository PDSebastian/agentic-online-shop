package ro.mycode.onlineshop.products.dto;

import java.math.BigDecimal;
import java.time.Instant;
import ro.mycode.onlineshop.categories.dto.CategoryResponse;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Integer stock,
        Instant createdAt,
        CategoryResponse category) {
}
