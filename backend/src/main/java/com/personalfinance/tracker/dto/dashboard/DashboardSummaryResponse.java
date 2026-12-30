package com.personalfinance.tracker.dto.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Aggregated income, expense, net balance, and transaction count for the authenticated user.
 */
public record DashboardSummaryResponse(
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance,
        long totalTransactions,
        LocalDate startDate,
        LocalDate endDate
) {
}
