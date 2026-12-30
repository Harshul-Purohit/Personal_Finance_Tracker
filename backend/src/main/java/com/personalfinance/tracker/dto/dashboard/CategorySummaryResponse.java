package com.personalfinance.tracker.dto.dashboard;

import java.math.BigDecimal;

/**
 * Category-level total amount and transaction count sorted by total amount descending.
 */
public record CategorySummaryResponse(
        String category,
        BigDecimal totalAmount,
        long transactionCount
) {
}
