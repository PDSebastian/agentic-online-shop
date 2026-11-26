package ro.mycode.onlineshop.system.exceptions;

public abstract class NotFoundException extends RuntimeException {

    protected NotFoundException(String message) {
        super(message);
    }
}
