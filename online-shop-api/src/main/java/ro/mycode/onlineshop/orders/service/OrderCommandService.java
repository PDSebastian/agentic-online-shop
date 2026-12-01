package ro.mycode.onlineshop.orders.service;

import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.model.OrderStatus;
import ro.mycode.onlineshop.users.model.CurrentUser;

public interface OrderCommandService {

    OrderResponse place(CurrentUser user);

    OrderResponse updateStatus(Long id, OrderStatus status);
}
