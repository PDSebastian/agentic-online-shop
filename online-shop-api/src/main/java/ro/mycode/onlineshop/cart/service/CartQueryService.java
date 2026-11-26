package ro.mycode.onlineshop.cart.service;

import ro.mycode.onlineshop.cart.dto.CartResponse;

public interface CartQueryService {

    CartResponse getCart(String email);
}
