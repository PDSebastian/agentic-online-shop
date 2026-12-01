package ro.mycode.onlineshop.cart.service;

import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.users.model.CurrentUser;

public interface CartQueryService {

    CartResponse getCart(CurrentUser user);
}
