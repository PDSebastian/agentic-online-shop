package ro.mycode.onlineshop.products.exceptions;

import ro.mycode.onlineshop.system.exceptions.ConflictException;

public class ProductAlreadyExistsException extends ConflictException {

    public ProductAlreadyExistsException(String name) {
        super("Product with name '" + name + "' already exists");
    }
}
