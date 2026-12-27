package com.personalfinance.tracker.dto;

/**
 * Response payload returned upon successful user login.
 */
public record AuthResponse(String token, String tokenType, UserResponse user) {
}
