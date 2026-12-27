package com.personalfinance.tracker.dto;

/**
 * Public-safe representation of an authenticated user without any password fields.
 */
public record UserResponse(String id, String name, String email) {
}
