package ro.mycode.onlineshop.products;

import java.math.BigDecimal;
import java.time.Instant;
import ro.mycode.onlineshop.categories.CategoryFixtures;
import ro.mycode.onlineshop.products.dto.ProductRequest;
import ro.mycode.onlineshop.products.dto.ProductResponse;
import ro.mycode.onlineshop.products.model.Product;

public final class ProductFixtures {

    public static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");

    private ProductFixtures() {
    }

    public static ProductRequest keyboardRequest() {
        return new ProductRequest("Mechanical Keyboard", "Hot-swappable switches", new BigDecimal("349.90"), 12, 1L);
    }

    public static Product keyboard(Long id) {
        return Product.builder()
                .id(id)
                .name("Mechanical Keyboard")
                .description("Hot-swappable switches")
                .price(new BigDecimal("349.90"))
                .stock(12)
                .createdAt(CREATED_AT)
                .category(CategoryFixtures.peripherals(1L))
                .build();
    }

    public static Product mouse(Long id) {
        return Product.builder()
                .id(id)
                .name("Wireless Mouse")
                .description("2.4 GHz receiver")
                .price(new BigDecimal("129.00"))
                .stock(30)
                .createdAt(CREATED_AT)
                .category(CategoryFixtures.peripherals(1L))
                .build();
    }

    public static ProductResponse keyboardResponse(Long id) {
        return new ProductResponse(id, "Mechanical Keyboard", "Hot-swappable switches",
                new BigDecimal("349.90"), 12, CREATED_AT, CategoryFixtures.peripheralsResponse(1L));
    }
}
