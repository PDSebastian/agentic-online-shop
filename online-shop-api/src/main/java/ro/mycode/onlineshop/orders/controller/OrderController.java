package ro.mycode.onlineshop.orders.controller;

import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.service.OrderCommandService;
import ro.mycode.onlineshop.orders.service.OrderQueryService;
import ro.mycode.onlineshop.users.model.CurrentUser;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderQueryService orderQueryService;
    private final OrderCommandService orderCommandService;

    @PostMapping
    @PreAuthorize("hasAuthority('ORDER_CREATE')")
    public ResponseEntity<OrderResponse> place(JwtAuthenticationToken authentication) {
        OrderResponse placed = orderCommandService.place(CurrentUser.from(authentication.getToken()));
        return ResponseEntity.created(URI.create("/api/orders/" + placed.id())).body(placed);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ORDER_READ_OWN')")
    public List<OrderResponse> findAll(JwtAuthenticationToken authentication) {
        return orderQueryService.findAllByUser(CurrentUser.from(authentication.getToken()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ORDER_READ_OWN')")
    public OrderResponse findById(JwtAuthenticationToken authentication, @PathVariable Long id) {
        return orderQueryService.findByIdForUser(CurrentUser.from(authentication.getToken()), id);
    }
}
