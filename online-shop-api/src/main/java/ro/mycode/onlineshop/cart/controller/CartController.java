package ro.mycode.onlineshop.cart.controller;

import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ro.mycode.onlineshop.cart.dto.AddCartItemRequest;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.dto.UpdateCartItemRequest;
import ro.mycode.onlineshop.cart.service.CartCommandService;
import ro.mycode.onlineshop.cart.service.CartQueryService;

@RestController
@RequestMapping("/api/cart")
@PreAuthorize("hasAuthority('CART_MANAGE')")
@RequiredArgsConstructor
public class CartController {

    private final CartQueryService cartQueryService;
    private final CartCommandService cartCommandService;

    @GetMapping
    public CartResponse getCart(Principal principal) {
        return cartQueryService.getCart(principal.getName());
    }

    @PostMapping("/items")
    public CartResponse addItem(Principal principal, @Valid @RequestBody AddCartItemRequest request) {
        return cartCommandService.addItem(principal.getName(), request);
    }

    @PutMapping("/items/{productId}")
    public CartResponse updateItem(Principal principal, @PathVariable Long productId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return cartCommandService.updateItem(principal.getName(), productId, request);
    }

    @DeleteMapping("/items/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(Principal principal, @PathVariable Long productId) {
        cartCommandService.removeItem(principal.getName(), productId);
    }
}
