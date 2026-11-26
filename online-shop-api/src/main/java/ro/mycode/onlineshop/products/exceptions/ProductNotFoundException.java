package ro.mycode.onlineshop.products.exceptions;

import ro.mycode.onlineshop.system.exceptions.NotFoundException;

public class ProductNotFoundException extends NotFoundException {

    public ProductNotFoundException(Long id) {
        super("Product with id " + id + " was not found");
    }
}
