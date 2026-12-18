package com.fashionstore.exception;

/**
 * Unchecked exception thrown when request or domain input fails validation.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
