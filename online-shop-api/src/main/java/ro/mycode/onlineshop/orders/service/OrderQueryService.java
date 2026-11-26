package ro.mycode.onlineshop.orders.service;

import java.util.List;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.dto.OrderSearchRequest;
import ro.mycode.onlineshop.system.PageResponse;

public interface OrderQueryService {

    List<OrderResponse> findAllByUser(String email);

    OrderResponse findByIdForUser(String email, Long id);

    PageResponse<OrderResponse> search(OrderSearchRequest request);
}
