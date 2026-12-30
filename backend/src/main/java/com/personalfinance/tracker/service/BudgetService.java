package com.personalfinance.tracker.service;

import com.personalfinance.tracker.dto.budget.BudgetRequest;
import com.personalfinance.tracker.dto.budget.BudgetResponse;
import com.personalfinance.tracker.dto.budget.BudgetStatusResponse;
import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.exception.BudgetNotFoundException;
import com.personalfinance.tracker.exception.DuplicateBudgetException;
import com.personalfinance.tracker.exception.InvalidBudgetException;
import com.personalfinance.tracker.exception.InvalidCredentialsException;
import com.personalfinance.tracker.model.Budget;
import com.personalfinance.tracker.model.BudgetStatus;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.repository.BudgetRepository;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Business logic for user-owned monthly category budgets and real-time expense tracking.
 */
@Service
public class BudgetService {

    public static final BigDecimal NEAR_LIMIT_THRESHOLD_PERCENT = new BigDecimal("80.00");
    public static final BigDecimal EXCEEDED_THRESHOLD_PERCENT = new BigDecimal("100.00");

    private static final BigDecimal ZERO_AMOUNT = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int MIN_MONTH = 1;
    private static final int MAX_MONTH = 12;
    private static final int MIN_YEAR = 1900;
    private static final int MAX_YEAR = 9999;

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;

    public BudgetService(BudgetRepository budgetRepository, TransactionRepository transactionRepository) {
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
    }

    public BudgetResponse createBudget(BudgetRequest request, AuthenticatedUser authenticatedUser) {
        String userId = requireUserId(authenticatedUser);
        validateBudgetRequest(request);

        String normalizedCategory = Budget.normalizeCategoryKey(request.category());
        boolean exists = budgetRepository.existsByUserIdAndNormalizedCategoryAndMonthAndYear(
                userId, normalizedCategory, request.month(), request.year());
        if (exists) {
            throw new DuplicateBudgetException("A budget already exists for this category, month, and year");
        }

        Instant now = Instant.now();
        Budget budget = new Budget(
                userId,
                request.category(),
                nonNullMoney(request.monthlyLimit()),
                request.month(),
                request.year(),
                now,
                now
        );

        Budget saved = budgetRepository.save(budget);
        return BudgetResponse.from(saved);
    }

    public List<BudgetResponse> getBudgets(
            AuthenticatedUser authenticatedUser,
            Integer month,
            Integer year
    ) {
        String userId = requireUserId(authenticatedUser);
        if (month != null) {
            validateMonth(month);
        }
        if (year != null) {
            validateYear(year);
        }

        List<Budget> budgets;
        if (month != null && year != null) {
            budgets = budgetRepository.findByUserIdAndMonthAndYearOrderByCategoryAsc(userId, month, year);
        } else if (month != null) {
            budgets = budgetRepository.findByUserIdAndMonthOrderByYearDescCategoryAsc(userId, month);
        } else if (year != null) {
            budgets = budgetRepository.findByUserIdAndYearOrderByMonthAscCategoryAsc(userId, year);
        } else {
            budgets = budgetRepository.findByUserIdOrderByYearDescMonthDescCategoryAsc(userId);
        }

        return budgets.stream().map(BudgetResponse::from).toList();
    }

    public BudgetResponse getBudgetById(String id, AuthenticatedUser authenticatedUser) {
        String userId = requireUserId(authenticatedUser);
        String budgetId = requireBudgetId(id);

        Budget budget = budgetRepository.findByIdAndUserId(budgetId, userId)
                .orElseThrow(() -> new BudgetNotFoundException("Budget not found"));
        return BudgetResponse.from(budget);
    }

    public BudgetResponse updateBudget(
            String id,
            BudgetRequest request,
            AuthenticatedUser authenticatedUser
    ) {
        String userId = requireUserId(authenticatedUser);
        String budgetId = requireBudgetId(id);
        validateBudgetRequest(request);

        Budget existing = budgetRepository.findByIdAndUserId(budgetId, userId)
                .orElseThrow(() -> new BudgetNotFoundException("Budget not found"));

        String normalizedCategory = Budget.normalizeCategoryKey(request.category());
        budgetRepository.findByUserIdAndNormalizedCategoryAndMonthAndYear(
                userId, normalizedCategory, request.month(), request.year()
        ).ifPresent(conflict -> {
            if (!conflict.getId().equals(existing.getId())) {
                throw new DuplicateBudgetException("A budget already exists for this category, month, and year");
            }
        });

        existing.setCategory(request.category());
        existing.setMonthlyLimit(nonNullMoney(request.monthlyLimit()));
        existing.setMonth(request.month());
        existing.setYear(request.year());
        existing.setUpdatedAt(Instant.now());

        Budget saved = budgetRepository.save(existing);
        return BudgetResponse.from(saved);
    }

    public void deleteBudget(String id, AuthenticatedUser authenticatedUser) {
        String userId = requireUserId(authenticatedUser);
        String budgetId = requireBudgetId(id);

        long deletedCount = budgetRepository.deleteByIdAndUserId(budgetId, userId);
        if (deletedCount == 0) {
            throw new BudgetNotFoundException("Budget not found");
        }
    }

    public List<BudgetStatusResponse> getBudgetStatus(
            AuthenticatedUser authenticatedUser,
            Integer month,
            Integer year
    ) {
        String userId = requireUserId(authenticatedUser);

        LocalDate today = LocalDate.now();
        int resolvedMonth = month != null ? month : today.getMonthValue();
        int resolvedYear = year != null ? year : today.getYear();
        validateMonth(resolvedMonth);
        validateYear(resolvedYear);

        List<Budget> budgets = budgetRepository.findByUserIdAndMonthAndYearOrderByCategoryAsc(
                userId, resolvedMonth, resolvedYear);
        if (budgets.isEmpty()) {
            return List.of();
        }

        LocalDate monthStart = LocalDate.of(resolvedYear, resolvedMonth, 1);
        LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());

        List<CategorySummaryResponse> expenseSummaries = transactionRepository.aggregateCategorySummary(
                userId, TransactionType.EXPENSE, monthStart, monthEnd);

        Map<String, BigDecimal> spentByNormalizedCategory = new HashMap<>();
        if (expenseSummaries != null) {
            for (CategorySummaryResponse summary : expenseSummaries) {
                String key = Budget.normalizeCategoryKey(summary.category());
                if (key != null && !key.isBlank()) {
                    spentByNormalizedCategory.merge(key, nonNullMoney(summary.totalAmount()), BigDecimal::add);
                }
            }
        }

        return budgets.stream()
                .map(budget -> buildStatusResponse(
                        budget,
                        nonNullMoney(spentByNormalizedCategory.get(budget.getNormalizedCategory()))
                ))
                .toList();
    }

    private BudgetStatusResponse buildStatusResponse(Budget budget, BigDecimal spentAmount) {
        BigDecimal monthlyLimit = nonNullMoney(budget.getMonthlyLimit());
        BigDecimal remainingAmount = monthlyLimit.subtract(spentAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal utilizationPercentage = monthlyLimit.compareTo(BigDecimal.ZERO) > 0
                ? spentAmount.multiply(HUNDRED).divide(monthlyLimit, 2, RoundingMode.HALF_UP)
                : ZERO_AMOUNT;
        BudgetStatus status = resolveStatus(utilizationPercentage);

        return new BudgetStatusResponse(
                budget.getId(),
                budget.getCategory(),
                monthlyLimit,
                spentAmount,
                remainingAmount,
                utilizationPercentage,
                status,
                budget.getMonth(),
                budget.getYear()
        );
    }

    private BudgetStatus resolveStatus(BigDecimal utilizationPercentage) {
        if (utilizationPercentage.compareTo(EXCEEDED_THRESHOLD_PERCENT) >= 0) {
            return BudgetStatus.EXCEEDED;
        }
        if (utilizationPercentage.compareTo(NEAR_LIMIT_THRESHOLD_PERCENT) >= 0) {
            return BudgetStatus.NEAR_LIMIT;
        }
        return BudgetStatus.UNDER_BUDGET;
    }

    private String requireUserId(AuthenticatedUser authenticatedUser) {
        if (authenticatedUser == null || authenticatedUser.getId() == null || authenticatedUser.getId().isBlank()) {
            throw new InvalidCredentialsException("Authentication is required");
        }
        return authenticatedUser.getId();
    }

    private String requireBudgetId(String id) {
        if (id == null || id.isBlank()) {
            throw new InvalidBudgetException("Budget ID is required");
        }
        return id.trim();
    }

    private void validateBudgetRequest(BudgetRequest request) {
        if (request == null) {
            throw new InvalidBudgetException("Budget request is required");
        }
        if (request.category() == null || request.category().isBlank()) {
            throw new InvalidBudgetException("Category is required");
        }
        if (request.monthlyLimit() == null || request.monthlyLimit().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidBudgetException("Monthly limit must be greater than zero");
        }
        validateMonth(request.month());
        validateYear(request.year());
    }

    private void validateMonth(Integer month) {
        if (month == null || month < MIN_MONTH || month > MAX_MONTH) {
            throw new InvalidBudgetException("Month must be between 1 and 12");
        }
    }

    private void validateYear(Integer year) {
        if (year == null || year < MIN_YEAR || year > MAX_YEAR) {
            throw new InvalidBudgetException("Year must be between 1900 and 9999");
        }
    }

    private BigDecimal nonNullMoney(BigDecimal value) {
        return value != null ? value.setScale(2, RoundingMode.HALF_UP) : ZERO_AMOUNT;
    }
}
