package com.personalfinance.tracker.dto;

/**
 * Response payload for the backend health-check endpoint.
 */
public record HealthResponse(String status, String message) {
}
