package ro.mycode.onlineshop.auth.exceptions;

import ro.mycode.onlineshop.system.exceptions.ConflictException;

public class EmailAlreadyUsedException extends ConflictException {

    public EmailAlreadyUsedException(String email) {
        super("Email '" + email + "' is already registered");
    }
}
