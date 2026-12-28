package com.personalfinance.tracker.exception;

/**
 * Thrown when a requested transaction does not exist or is not owned by the authenticated user.
 */
public class TransactionNotFoundException extends RuntimeException {

    public TransactionNotFoundException(String message) {
        super(message);
    }
}
