package com.personalfinance.tracker.repository;

import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.dto.dashboard.DashboardSummaryResponse;
import com.personalfinance.tracker.dto.dashboard.MonthlySummaryResponse;
import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;

/**
 * Custom dynamic MongoDB query and aggregation operations scoped to a single authenticated user.
 */
public interface TransactionRepositoryCustom {

    List<Transaction> findByFilters(
            String userId,
            TransactionType type,
            String category,
            LocalDate startDate,
            LocalDate endDate,
            Sort sort
    );

    DashboardSummaryResponse aggregateDashboardSummary(
            String userId,
            LocalDate startDate,
            LocalDate endDate
    );

    List<CategorySummaryResponse> aggregateCategorySummary(
            String userId,
            TransactionType type,
            LocalDate startDate,
            LocalDate endDate
    );

    List<MonthlySummaryResponse> aggregateMonthlySummary(
            String userId,
            LocalDate startDate,
            LocalDate endDate
    );
}
