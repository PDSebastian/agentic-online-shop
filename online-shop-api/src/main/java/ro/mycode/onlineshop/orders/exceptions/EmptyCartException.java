package ro.mycode.onlineshop.orders.exceptions;

import ro.mycode.onlineshop.system.exceptions.ConflictException;

public class EmptyCartException extends ConflictException {

    public EmptyCartException() {
        super("Cannot place an order with an empty cart");
    }
}
