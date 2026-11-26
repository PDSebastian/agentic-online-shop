package ro.mycode.onlineshop.orders.exceptions;

import ro.mycode.onlineshop.system.exceptions.NotFoundException;

public class OrderNotFoundException extends NotFoundException {

    public OrderNotFoundException(Long id) {
        super("Order with id " + id + " was not found");
    }
}
