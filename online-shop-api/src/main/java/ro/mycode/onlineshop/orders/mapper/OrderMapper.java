package ro.mycode.onlineshop.orders.mapper;

import java.math.BigDecimal;
import ro.mycode.onlineshop.orders.dto.OrderItemResponse;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.model.Order;
import ro.mycode.onlineshop.orders.model.OrderItem;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getTotal(),
                order.getCreatedAt(),
                order.getUser().getEmail(),
                order.getItems().stream().map(OrderMapper::toItemResponse).toList());
    }

    private static OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(
                item.getProductId(),
                item.getProductName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
    }
}
