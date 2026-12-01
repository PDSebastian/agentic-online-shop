package ro.mycode.onlineshop.cart.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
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
import ro.mycode.onlineshop.users.model.CurrentUser;

@RestController
@RequestMapping("/api/cart")
@PreAuthorize("hasAuthority('CART_MANAGE')")
@RequiredArgsConstructor
public class CartController {

    private final CartQueryService cartQueryService;
    private final CartCommandService cartCommandService;

    @GetMapping
    public CartResponse getCart(JwtAuthenticationToken authentication) {
        return cartQueryService.getCart(CurrentUser.from(authentication.getToken()));
    }

    @PostMapping("/items")
    public CartResponse addItem(JwtAuthenticationToken authentication, @Valid @RequestBody AddCartItemRequest request) {
        return cartCommandService.addItem(CurrentUser.from(authentication.getToken()), request);
    }

    @PutMapping("/items/{productId}")
    public CartResponse updateItem(JwtAuthenticationToken authentication, @PathVariable Long productId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return cartCommandService.updateItem(CurrentUser.from(authentication.getToken()), productId, request);
    }

    @DeleteMapping("/items/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(JwtAuthenticationToken authentication, @PathVariable Long productId) {
        cartCommandService.removeItem(CurrentUser.from(authentication.getToken()), productId);
    }
}
