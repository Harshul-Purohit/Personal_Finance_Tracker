package com.personalfinance.tracker.exception;

/**
 * Thrown when transaction query parameters or business rules are invalid.
 */
public class InvalidTransactionException extends RuntimeException {

    public InvalidTransactionException(String message) {
        super(message);
    }
}
