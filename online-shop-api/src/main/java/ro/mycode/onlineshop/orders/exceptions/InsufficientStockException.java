package ro.mycode.onlineshop.orders.exceptions;

import ro.mycode.onlineshop.system.exceptions.ConflictException;

public class InsufficientStockException extends ConflictException {

    public InsufficientStockException(String productName, int available, int requested) {
        super("Insufficient stock for product '" + productName + "': requested " + requested
                + ", available " + available);
    }
}
