package ro.mycode.onlineshop.cart.exceptions;

import ro.mycode.onlineshop.system.exceptions.NotFoundException;

public class CartItemNotFoundException extends NotFoundException {

    public CartItemNotFoundException(Long productId) {
        super("Product with id " + productId + " is not in the cart");
    }
}
