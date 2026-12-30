package com.personalfinance.tracker.dto.budget;

import com.personalfinance.tracker.model.BudgetStatus;
import java.math.BigDecimal;

/**
 * API response combining a category budget limit with actual monthly expense tracking.
 */
public record BudgetStatusResponse(
        String budgetId,
        String category,
        BigDecimal monthlyLimit,
        BigDecimal spentAmount,
        BigDecimal remainingAmount,
        BigDecimal utilizationPercentage,
        BudgetStatus status,
        Integer month,
        Integer year
) {
}
