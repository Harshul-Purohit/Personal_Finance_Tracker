package com.personalfinance.tracker.dto.dashboard;

import java.math.BigDecimal;

/**
 * Chronological monthly income and expense totals formatted as {@code yyyy-MM}.
 */
public record MonthlySummaryResponse(
        String month,
        BigDecimal totalIncome,
        BigDecimal totalExpense
) {
}
