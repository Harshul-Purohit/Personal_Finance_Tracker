package com.personalfinance.tracker.repository;

import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;

/**
 * Custom dynamic MongoDB query operations scoped to a single authenticated user.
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
}
