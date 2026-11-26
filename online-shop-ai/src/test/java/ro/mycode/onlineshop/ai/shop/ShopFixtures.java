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
                new BigDecimal("349.90"), 12, Instant.parse("2026-11-01T10:00:00Z"), new CategoryResponse(1L, "Keyboards"));
    }

    public static ProductResponse wirelessMouse() {
        return product(2L, "Wireless Mouse", "Ergonomic wireless mouse with 2.4 GHz receiver, 12 months battery life",
                "89.90", 40, "Mice");
    }

    public static ProductResponse monitor4k() {
        return product(3L, "27 inch 4K Monitor", "IPS panel, 3840x2160 resolution, 60 Hz, HDMI and DisplayPort",
                "1499.00", 8, "Monitors");
    }

    public static ProductResponse headphones() {
        return product(4L, "Studio Headphones", "Closed-back over-ear headphones for mixing and monitoring",
                "429.00", 15, "Audio");
    }

    private static ProductResponse product(Long id, String name, String description, String price, int stock, String category) {
        return new ProductResponse(id, name, description, new BigDecimal(price), stock,
                Instant.parse("2026-11-01T10:00:00Z"), new CategoryResponse(id, category));
    }

    public static OrderResponse order() {
        return new OrderResponse(7L, "NEW", new BigDecimal("349.90"), Instant.parse("2026-11-02T09:30:00Z"),
                "ana@example.com",
                List.of(new OrderItemResponse(1L, "Mechanical Keyboard", new BigDecimal("349.90"), 1,
                        new BigDecimal("349.90"))));
    }
}
