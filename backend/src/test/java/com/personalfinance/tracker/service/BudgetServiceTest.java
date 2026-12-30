package com.personalfinance.tracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.personalfinance.tracker.dto.budget.BudgetRequest;
import com.personalfinance.tracker.dto.budget.BudgetResponse;
import com.personalfinance.tracker.dto.budget.BudgetStatusResponse;
import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.exception.BudgetNotFoundException;
import com.personalfinance.tracker.exception.DuplicateBudgetException;
import com.personalfinance.tracker.exception.InvalidBudgetException;
import com.personalfinance.tracker.model.Budget;
import com.personalfinance.tracker.model.BudgetStatus;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.BudgetRepository;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private TransactionRepository transactionRepository;

    private BudgetService budgetService;
    private AuthenticatedUser userA;

    @BeforeEach
    void setUp() {
        budgetService = new BudgetService(budgetRepository, transactionRepository);
        User user = new User("User A", "a@example.com", "hash", Instant.now(), Instant.now());
        user.setId("user-a");
        userA = new AuthenticatedUser(user);
    }

    @Test
    void createBudgetNormalizesCategoryAndSavesScopedToUser() {
        BudgetRequest request = new BudgetRequest("  Food  ", new BigDecimal("10000"), 1, 2027);
        when(budgetRepository.existsByUserIdAndNormalizedCategoryAndMonthAndYear("user-a", "food", 1, 2027))
                .thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenAnswer(inv -> {
            Budget b = inv.getArgument(0);
            b.setId("budget-1");
            return b;
        });

        BudgetResponse response = budgetService.createBudget(request, userA);

        assertThat(response.id()).isEqualTo("budget-1");
        assertThat(response.category()).isEqualTo("Food");
        assertThat(response.monthlyLimit()).isEqualByComparingTo("10000.00");
        assertThat(response.month()).isEqualTo(1);
        assertThat(response.year()).isEqualTo(2027);
    }

    @Test
    void createBudgetRejectsDuplicateCategoryMonthYearCaseInsensitively() {
        BudgetRequest request = new BudgetRequest("food", new BigDecimal("5000.00"), 1, 2027);
        when(budgetRepository.existsByUserIdAndNormalizedCategoryAndMonthAndYear("user-a", "food", 1, 2027))
                .thenReturn(true);

        assertThatThrownBy(() -> budgetService.createBudget(request, userA))
                .isInstanceOf(DuplicateBudgetException.class)
                .hasMessage("A budget already exists for this category, month, and year");
    }

    @Test
    void createBudgetRejectsInvalidAmountAndMonth() {
        BudgetRequest zeroLimit = new BudgetRequest("Food", BigDecimal.ZERO, 1, 2027);
        assertThatThrownBy(() -> budgetService.createBudget(zeroLimit, userA))
                .isInstanceOf(InvalidBudgetException.class)
                .hasMessage("Monthly limit must be greater than zero");

        BudgetRequest badMonth = new BudgetRequest("Food", new BigDecimal("1000.00"), 13, 2027);
        assertThatThrownBy(() -> budgetService.createBudget(badMonth, userA))
                .isInstanceOf(InvalidBudgetException.class)
                .hasMessage("Month must be between 1 and 12");
    }

    @Test
    void updateBudgetPreservesOwnerAndCreatedAtAndRejectsConflict() {
        Instant originalCreated = Instant.parse("2026-12-01T10:00:00Z");
        Budget existing = new Budget("user-a", "Food", new BigDecimal("8000.00"), 1, 2027, originalCreated, originalCreated);
        existing.setId("budget-1");

        Budget conflicting = new Budget("user-a", "Travel", new BigDecimal("3000.00"), 1, 2027, originalCreated, originalCreated);
        conflicting.setId("budget-2");

        when(budgetRepository.findByIdAndUserId("budget-1", "user-a")).thenReturn(Optional.of(existing));
        when(budgetRepository.findByUserIdAndNormalizedCategoryAndMonthAndYear("user-a", "travel", 1, 2027))
                .thenReturn(Optional.of(conflicting));

        assertThatThrownBy(() -> budgetService.updateBudget(
                "budget-1",
                new BudgetRequest("Travel", new BigDecimal("4000.00"), 1, 2027),
                userA))
                .isInstanceOf(DuplicateBudgetException.class);

        when(budgetRepository.findByUserIdAndNormalizedCategoryAndMonthAndYear("user-a", "food", 1, 2027))
                .thenReturn(Optional.of(existing));
        when(budgetRepository.save(any(Budget.class))).thenAnswer(inv -> inv.getArgument(0));

        BudgetResponse updated = budgetService.updateBudget(
                "budget-1",
                new BudgetRequest("Food", new BigDecimal("12000.00"), 1, 2027),
                userA);

        assertThat(updated.monthlyLimit()).isEqualByComparingTo("12000.00");
        assertThat(updated.createdAt()).isEqualTo(originalCreated);
    }

    @Test
    void deleteBudgetThrowsNotFoundWhenMissingOrUnowned() {
        when(budgetRepository.deleteByIdAndUserId("budget-x", "user-a")).thenReturn(0L);

        assertThatThrownBy(() -> budgetService.deleteBudget("budget-x", userA))
                .isInstanceOf(BudgetNotFoundException.class)
                .hasMessage("Budget not found");
    }

    @Test
    void getBudgetStatusCalculatesUnderNearAndExceededThresholdsUsingBigDecimal() {
        Budget food = new Budget("user-a", "Food", new BigDecimal("10000.00"), 2, 2024, Instant.now(), Instant.now());
        food.setId("b-food");
        Budget travel = new Budget("user-a", "Travel", new BigDecimal("5000.00"), 2, 2024, Instant.now(), Instant.now());
        travel.setId("b-travel");
        Budget rent = new Budget("user-a", "Rent", new BigDecimal("20000.00"), 2, 2024, Instant.now(), Instant.now());
        rent.setId("b-rent");
        Budget health = new Budget("user-a", "Healthcare", new BigDecimal("3000.00"), 2, 2024, Instant.now(), Instant.now());
        health.setId("b-health");

        when(budgetRepository.findByUserIdAndMonthAndYearOrderByCategoryAsc("user-a", 2, 2024))
                .thenReturn(List.of(food, health, rent, travel));

        // 2024 is a leap year -> month bounds should be 2024-02-01 to 2024-02-29
        LocalDate start = LocalDate.of(2024, 2, 1);
        LocalDate end = LocalDate.of(2024, 2, 29);

        when(transactionRepository.aggregateCategorySummary("user-a", TransactionType.EXPENSE, start, end))
                .thenReturn(List.of(
                        new CategorySummaryResponse("food", new BigDecimal("7999.00"), 4L),
                        new CategorySummaryResponse("Food", new BigDecimal("1.00"), 1L),   // sum = 8000.00 -> 80.00% NEAR_LIMIT
                        new CategorySummaryResponse("Travel", new BigDecimal("6000.00"), 2L), // 120.00% EXCEEDED
                        new CategorySummaryResponse("Rent", new BigDecimal("10000.00"), 1L)   // 50.00% UNDER_BUDGET
                        // Healthcare has no expenses -> 0.00% UNDER_BUDGET
                ));

        List<BudgetStatusResponse> statuses = budgetService.getBudgetStatus(userA, 2, 2024);

        assertThat(statuses).hasSize(4);

        BudgetStatusResponse foodStatus = statuses.get(0);
        assertThat(foodStatus.spentAmount()).isEqualByComparingTo("8000.00");
        assertThat(foodStatus.remainingAmount()).isEqualByComparingTo("2000.00");
        assertThat(foodStatus.utilizationPercentage()).isEqualByComparingTo("80.00");
        assertThat(foodStatus.status()).isEqualTo(BudgetStatus.NEAR_LIMIT);

        BudgetStatusResponse healthStatus = statuses.get(1);
        assertThat(healthStatus.spentAmount()).isEqualByComparingTo("0.00");
        assertThat(healthStatus.remainingAmount()).isEqualByComparingTo("3000.00");
        assertThat(healthStatus.utilizationPercentage()).isEqualByComparingTo("0.00");
        assertThat(healthStatus.status()).isEqualTo(BudgetStatus.UNDER_BUDGET);

        BudgetStatusResponse rentStatus = statuses.get(2);
        assertThat(rentStatus.utilizationPercentage()).isEqualByComparingTo("50.00");
        assertThat(rentStatus.status()).isEqualTo(BudgetStatus.UNDER_BUDGET);

        BudgetStatusResponse travelStatus = statuses.get(3);
        assertThat(travelStatus.spentAmount()).isEqualByComparingTo("6000.00");
        assertThat(travelStatus.remainingAmount()).isEqualByComparingTo("-1000.00");
        assertThat(travelStatus.utilizationPercentage()).isEqualByComparingTo("120.00");
        assertThat(travelStatus.status()).isEqualTo(BudgetStatus.EXCEEDED);
    }

    @Test
    void getBudgetStatusReturnsEmptyListWithoutQueryingTransactionsWhenNoBudgetsExist() {
        when(budgetRepository.findByUserIdAndMonthAndYearOrderByCategoryAsc("user-a", 1, 2027))
                .thenReturn(List.of());

        List<BudgetStatusResponse> result = budgetService.getBudgetStatus(userA, 1, 2027);

        assertThat(result).isEmpty();
        verify(budgetRepository).findByUserIdAndMonthAndYearOrderByCategoryAsc("user-a", 1, 2027);
        verifyNoInteractions(transactionRepository);
    }
}
