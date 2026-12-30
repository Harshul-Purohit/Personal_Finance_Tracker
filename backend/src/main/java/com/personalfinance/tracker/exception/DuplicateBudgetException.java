package com.personalfinance.tracker.exception;

/**
 * Thrown when creating or updating a budget conflicts with an existing category/month/year budget for the user.
 */
public class DuplicateBudgetException extends RuntimeException {

    public DuplicateBudgetException(String message) {
        super(message);
    }
}
