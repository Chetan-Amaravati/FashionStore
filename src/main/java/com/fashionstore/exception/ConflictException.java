package com.fashionstore.exception;

/**
 * Unchecked exception thrown on business conflicts such as insufficient stock or duplicate keys.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
