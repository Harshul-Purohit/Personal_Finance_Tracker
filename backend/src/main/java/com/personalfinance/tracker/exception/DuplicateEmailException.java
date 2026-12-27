package com.personalfinance.tracker.exception;

/**
 * Thrown when attempting to register with an email address already in use.
 */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String message) {
        super(message);
    }
}
