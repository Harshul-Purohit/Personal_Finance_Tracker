package com.personalfinance.tracker.exception;

/**
 * Thrown when a requested budget record cannot be found for the authenticated user.
 */
public class BudgetNotFoundException extends RuntimeException {

    public BudgetNotFoundException(String message) {
        super(message);
    }
}
