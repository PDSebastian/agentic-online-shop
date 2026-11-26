package ro.mycode.onlineshop.categories.exceptions;

import ro.mycode.onlineshop.system.exceptions.ConflictException;

public class CategoryInUseException extends ConflictException {

    public CategoryInUseException(Long id) {
        super("Category with id " + id + " still has products");
    }
}
