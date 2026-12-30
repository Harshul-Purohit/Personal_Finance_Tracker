package com.personalfinance.tracker.dto.budget;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Validated request payload for creating or updating a monthly category budget.
 */
public record BudgetRequest(
        @NotBlank(message = "Category is required")
        @Size(max = 50, message = "Category must not exceed 50 characters")
        String category,

        @NotNull(message = "Monthly limit is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Monthly limit must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "Monthly limit must have at most 12 integer digits and 2 decimal places")
        BigDecimal monthlyLimit,

        @NotNull(message = "Month is required")
        @Min(value = 1, message = "Month must be between 1 and 12")
        @Max(value = 12, message = "Month must be between 1 and 12")
        Integer month,

        @NotNull(message = "Year is required")
        @Min(value = 1900, message = "Year must be between 1900 and 9999")
        @Max(value = 9999, message = "Year must be between 1900 and 9999")
        Integer year
) {
}
