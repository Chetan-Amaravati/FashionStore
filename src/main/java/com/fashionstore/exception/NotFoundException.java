package com.fashionstore.exception;

/**
 * Unchecked exception thrown when a requested entity or resource does not exist.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
