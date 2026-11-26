package ro.mycode.onlineshop.ai.shop;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import ro.mycode.onlineshop.ai.shop.dto.CategoryResponse;
import ro.mycode.onlineshop.ai.shop.dto.OrderItemResponse;
import ro.mycode.onlineshop.ai.shop.dto.OrderResponse;
import ro.mycode.onlineshop.ai.shop.dto.ProductResponse;

public final class ShopFixtures {

    private ShopFixtures() {
    }

    public static CategoryResponse peripherals() {
        return new CategoryResponse(1L, "Peripherals");
    }

    public static ProductResponse keyboard() {
        return new ProductResponse(1L, "Mechanical Keyboard", "Tactile switches, full size",
                new BigDecimal("349.90"), 12, Instant.parse("2026-11-01T10:00:00Z"), peripherals());
    }

    public static OrderResponse order() {
        return new OrderResponse(7L, "NEW", new BigDecimal("349.90"), Instant.parse("2026-11-02T09:30:00Z"),
                "ana@example.com",
                List.of(new OrderItemResponse(1L, "Mechanical Keyboard", new BigDecimal("349.90"), 1,
                        new BigDecimal("349.90"))));
    }
}
