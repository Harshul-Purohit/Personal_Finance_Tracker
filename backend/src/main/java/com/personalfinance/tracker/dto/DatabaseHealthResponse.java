package com.personalfinance.tracker.dto;

/**
 * Response payload for live MongoDB connectivity verification without exposing credentials.
 */
public record DatabaseHealthResponse(String status, String database, String message) {
}
