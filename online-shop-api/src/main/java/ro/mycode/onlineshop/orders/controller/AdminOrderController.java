package ro.mycode.onlineshop.orders.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.dto.OrderSearchRequest;
import ro.mycode.onlineshop.orders.dto.UpdateOrderStatusRequest;
import ro.mycode.onlineshop.orders.service.OrderCommandService;
import ro.mycode.onlineshop.orders.service.OrderQueryService;
import ro.mycode.onlineshop.system.PageResponse;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderQueryService orderQueryService;
    private final OrderCommandService orderCommandService;

    @GetMapping
    @PreAuthorize("hasAuthority('ORDER_READ_ALL')")
    public PageResponse<OrderResponse> search(@Valid OrderSearchRequest request) {
        return orderQueryService.search(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ORDER_READ_ALL')")
    public OrderResponse findById(@PathVariable Long id) {
        return orderQueryService.findById(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ORDER_MANAGE')")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest request) {
        return orderCommandService.updateStatus(id, request.status());
    }
}
