package com.personalfinance.tracker.service;

import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.dto.dashboard.DashboardSummaryResponse;
import com.personalfinance.tracker.dto.dashboard.MonthlySummaryResponse;
import com.personalfinance.tracker.exception.InvalidCredentialsException;
import com.personalfinance.tracker.exception.InvalidTransactionException;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Provides user-scoped financial summaries, category breakdowns, and monthly trends
 * using MongoDB aggregations and {@link BigDecimal} arithmetic.
 */
@Service
public class DashboardService {

    private static final BigDecimal ZERO_AMOUNT = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final int MIN_YEAR = 1900;
    private static final int MAX_YEAR = 9999;

    private final TransactionRepository transactionRepository;

    public DashboardService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public DashboardSummaryResponse getSummary(
            AuthenticatedUser authenticatedUser,
            LocalDate startDate,
            LocalDate endDate
    ) {
        String userId = requireUserId(authenticatedUser);
        validateDateRange(startDate, endDate);

        DashboardSummaryResponse summary = transactionRepository.aggregateDashboardSummary(userId, startDate, endDate);
        if (summary == null) {
            return new DashboardSummaryResponse(ZERO_AMOUNT, ZERO_AMOUNT, ZERO_AMOUNT, 0L, startDate, endDate);
        }

        BigDecimal totalIncome = nonNullMoney(summary.totalIncome());
        BigDecimal totalExpense = nonNullMoney(summary.totalExpense());
        BigDecimal balance = totalIncome.subtract(totalExpense).setScale(2, RoundingMode.HALF_UP);

        return new DashboardSummaryResponse(
                totalIncome,
                totalExpense,
                balance,
                summary.totalTransactions(),
                startDate,
                endDate
        );
    }

    public List<CategorySummaryResponse> getCategorySummary(
            AuthenticatedUser authenticatedUser,
            TransactionType type,
            LocalDate startDate,
            LocalDate endDate
    ) {
        String userId = requireUserId(authenticatedUser);
        validateDateRange(startDate, endDate);

        List<CategorySummaryResponse> categories =
                transactionRepository.aggregateCategorySummary(userId, type, startDate, endDate);
        return categories != null ? categories : List.of();
    }

    public List<MonthlySummaryResponse> getMonthlySummary(
            AuthenticatedUser authenticatedUser,
            Integer year,
            LocalDate startDate,
            LocalDate endDate
    ) {
        String userId = requireUserId(authenticatedUser);

        LocalDate effectiveStart = startDate;
        LocalDate effectiveEnd = endDate;

        if (year != null) {
            if (startDate != null || endDate != null) {
                throw new InvalidTransactionException("Cannot combine year parameter with startDate or endDate");
            }
            if (year < MIN_YEAR || year > MAX_YEAR) {
                throw new InvalidTransactionException("Year must be between 1900 and 9999");
            }
            effectiveStart = LocalDate.of(year, 1, 1);
            effectiveEnd = LocalDate.of(year, 12, 31);
        } else {
            validateDateRange(effectiveStart, effectiveEnd);
        }

        List<MonthlySummaryResponse> monthly =
                transactionRepository.aggregateMonthlySummary(userId, effectiveStart, effectiveEnd);
        return monthly != null ? monthly : List.of();
    }

    private String requireUserId(AuthenticatedUser authenticatedUser) {
        if (authenticatedUser == null || authenticatedUser.getId() == null || authenticatedUser.getId().isBlank()) {
            throw new InvalidCredentialsException("Authentication is required");
        }
        return authenticatedUser.getId();
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new InvalidTransactionException("startDate cannot be after endDate");
        }
    }

    private BigDecimal nonNullMoney(BigDecimal value) {
        return value != null ? value.setScale(2, RoundingMode.HALF_UP) : ZERO_AMOUNT;
    }
}
