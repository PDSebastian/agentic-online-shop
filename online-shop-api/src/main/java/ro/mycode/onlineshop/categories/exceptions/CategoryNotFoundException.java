package ro.mycode.onlineshop.categories.exceptions;

import ro.mycode.onlineshop.system.exceptions.NotFoundException;

public class CategoryNotFoundException extends NotFoundException {

    public CategoryNotFoundException(Long id) {
        super("Category with id " + id + " was not found");
    }
}
