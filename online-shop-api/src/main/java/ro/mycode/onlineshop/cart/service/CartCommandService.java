package ro.mycode.onlineshop.cart.service;

import ro.mycode.onlineshop.cart.dto.AddCartItemRequest;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.dto.UpdateCartItemRequest;
import ro.mycode.onlineshop.users.model.CurrentUser;

public interface CartCommandService {

    CartResponse addItem(CurrentUser user, AddCartItemRequest request);

    CartResponse updateItem(CurrentUser user, Long productId, UpdateCartItemRequest request);

    void removeItem(CurrentUser user, Long productId);
}
