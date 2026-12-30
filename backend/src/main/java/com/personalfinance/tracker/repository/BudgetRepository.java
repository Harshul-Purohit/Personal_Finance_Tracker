package com.personalfinance.tracker.repository;

import com.personalfinance.tracker.model.Budget;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Spring Data MongoDB repository for {@link Budget} documents.
 * All lookup and deletion queries are strictly scoped to {@code userId}.
 */
public interface BudgetRepository extends MongoRepository<Budget, String> {

    List<Budget> findByUserIdOrderByYearDescMonthDescCategoryAsc(String userId);

    List<Budget> findByUserIdAndMonthAndYearOrderByCategoryAsc(String userId, Integer month, Integer year);

    List<Budget> findByUserIdAndMonthOrderByYearDescCategoryAsc(String userId, Integer month);

    List<Budget> findByUserIdAndYearOrderByMonthAscCategoryAsc(String userId, Integer year);

    Optional<Budget> findByIdAndUserId(String id, String userId);

    Optional<Budget> findByUserIdAndNormalizedCategoryAndMonthAndYear(
            String userId,
            String normalizedCategory,
            Integer month,
            Integer year
    );

    boolean existsByUserIdAndNormalizedCategoryAndMonthAndYear(
            String userId,
            String normalizedCategory,
            Integer month,
            Integer year
    );

    long deleteByIdAndUserId(String id, String userId);
}
