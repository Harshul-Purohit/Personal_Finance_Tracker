package com.personalfinance.tracker.exception;

/**
 * Thrown when an expected user record cannot be located.
 */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String message) {
        super(message);
    }
}
