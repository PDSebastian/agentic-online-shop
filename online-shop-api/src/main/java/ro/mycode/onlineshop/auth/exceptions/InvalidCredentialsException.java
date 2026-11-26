package ro.mycode.onlineshop.auth.exceptions;

import ro.mycode.onlineshop.system.exceptions.UnauthorizedException;

public class InvalidCredentialsException extends UnauthorizedException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
