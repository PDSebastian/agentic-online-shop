package ro.mycode.onlineshop.categories.exceptions;

import ro.mycode.onlineshop.system.exceptions.ConflictException;

public class CategoryAlreadyExistsException extends ConflictException {

    public CategoryAlreadyExistsException(String name) {
        super("Category with name '" + name + "' already exists");
    }
}
