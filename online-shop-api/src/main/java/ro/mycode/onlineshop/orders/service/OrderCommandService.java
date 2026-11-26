package ro.mycode.onlineshop.orders.service;

import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.model.OrderStatus;

public interface OrderCommandService {

    OrderResponse place(String email);

    OrderResponse updateStatus(Long id, OrderStatus status);
}
