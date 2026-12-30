package com.personalfinance.tracker.exception;

/**
 * Thrown when budget input parameters fail domain validation rules.
 */
public class InvalidBudgetException extends RuntimeException {

    public InvalidBudgetException(String message) {
        super(message);
    }
}
