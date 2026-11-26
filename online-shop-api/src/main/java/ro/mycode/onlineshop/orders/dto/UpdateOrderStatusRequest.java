package ro.mycode.onlineshop.orders.dto;

import jakarta.validation.constraints.NotNull;
import ro.mycode.onlineshop.orders.model.OrderStatus;

public record UpdateOrderStatusRequest(@NotNull OrderStatus status) {
}
