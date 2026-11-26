package ro.mycode.onlineshop.users.exceptions;

import ro.mycode.onlineshop.system.exceptions.NotFoundException;

public class UserNotFoundException extends NotFoundException {

    public UserNotFoundException(String email) {
        super("User with email '" + email + "' was not found");
    }
}
