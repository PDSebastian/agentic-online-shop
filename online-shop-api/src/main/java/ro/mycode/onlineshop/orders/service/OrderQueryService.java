package ro.mycode.onlineshop.orders.service;

import java.util.List;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.dto.OrderSearchRequest;
import ro.mycode.onlineshop.system.PageResponse;
import ro.mycode.onlineshop.users.model.CurrentUser;

public interface OrderQueryService {

    List<OrderResponse> findAllByUser(CurrentUser user);

    OrderResponse findByIdForUser(CurrentUser user, Long id);

    OrderResponse findById(Long id);

    PageResponse<OrderResponse> search(OrderSearchRequest request);
}
