package ro.mycode.onlineshop.cart.service;

import ro.mycode.onlineshop.cart.dto.AddCartItemRequest;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.dto.UpdateCartItemRequest;

public interface CartCommandService {

    CartResponse addItem(String email, AddCartItemRequest request);

    CartResponse updateItem(String email, Long productId, UpdateCartItemRequest request);

    void removeItem(String email, Long productId);
}
