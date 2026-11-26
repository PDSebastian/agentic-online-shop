package ro.mycode.onlineshop.orders.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ro.mycode.onlineshop.orders.model.OrderStatus;

public record OrderSearchRequest(
        OrderStatus status,
        @Min(0) Integer page,
        @Min(1) @Max(50) Integer size) {

    public OrderSearchRequest {
        page = page == null ? 0 : page;
        size = size == null ? 12 : size;
    }
}
