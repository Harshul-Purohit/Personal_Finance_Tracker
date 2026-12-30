package com.personalfinance.tracker.dto.budget;

import com.personalfinance.tracker.model.Budget;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * API response representation of a user-owned monthly budget.
 */
public record BudgetResponse(
        String id,
        String category,
        BigDecimal monthlyLimit,
        Integer month,
        Integer year,
        Instant createdAt,
        Instant updatedAt
) {

    public static BudgetResponse from(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCategory(),
                budget.getMonthlyLimit(),
                budget.getMonth(),
                budget.getYear(),
                budget.getCreatedAt(),
                budget.getUpdatedAt()
        );
    }
}
