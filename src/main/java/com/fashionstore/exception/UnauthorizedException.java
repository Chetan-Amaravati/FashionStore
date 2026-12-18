package com.fashionstore.exception;

/**
 * Unchecked exception thrown when authentication or authorization fails.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
