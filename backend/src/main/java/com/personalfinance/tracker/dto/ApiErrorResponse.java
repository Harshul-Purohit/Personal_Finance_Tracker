package com.personalfinance.tracker.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Standardized API error response returned by {@code GlobalExceptionHandler}.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
