package ro.mycode.onlineshop.orders.exceptions;

import ro.mycode.onlineshop.orders.model.OrderStatus;
import ro.mycode.onlineshop.system.exceptions.ConflictException;

public class InvalidOrderStatusTransitionException extends ConflictException {

    public InvalidOrderStatusTransitionException(Long id, OrderStatus from, OrderStatus to) {
        super("Order " + id + " cannot move from " + from + " to " + to);
    }
}
