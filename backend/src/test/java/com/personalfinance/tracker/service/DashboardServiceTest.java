package com.personalfinance.tracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.dto.dashboard.DashboardSummaryResponse;
import com.personalfinance.tracker.dto.dashboard.MonthlySummaryResponse;
import com.personalfinance.tracker.exception.InvalidTransactionException;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    private DashboardService dashboardService;
    private AuthenticatedUser userA;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(transactionRepository);
        User domainUser = new User("User A", "a@example.com", "hash", Instant.now(), Instant.now());
        domainUser.setId("user-a");
        userA = new AuthenticatedUser(domainUser);
    }

    @Test
    void getSummaryCalculatesBalanceAndHandlesDateRanges() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);
        when(transactionRepository.aggregateDashboardSummary("user-a", start, end))
                .thenReturn(new DashboardSummaryResponse(
                        new BigDecimal("50000.00"),
                        new BigDecimal("20000.00"),
                        new BigDecimal("30000.00"),
                        25L,
                        start,
                        end
                ));

        DashboardSummaryResponse summary = dashboardService.getSummary(userA, start, end);

        assertThat(summary.totalIncome()).isEqualByComparingTo("50000.00");
        assertThat(summary.totalExpense()).isEqualByComparingTo("20000.00");
        assertThat(summary.balance()).isEqualByComparingTo("30000.00");
        assertThat(summary.totalTransactions()).isEqualTo(25L);
        assertThat(summary.startDate()).isEqualTo(start);
        assertThat(summary.endDate()).isEqualTo(end);
    }

    @Test
    void getSummaryReturnsZeroValuesWhenRepositoryReturnsNull() {
        when(transactionRepository.aggregateDashboardSummary("user-a", null, null)).thenReturn(null);

        DashboardSummaryResponse summary = dashboardService.getSummary(userA, null, null);

        assertThat(summary.totalIncome()).isEqualByComparingTo("0.00");
        assertThat(summary.totalExpense()).isEqualByComparingTo("0.00");
        assertThat(summary.balance()).isEqualByComparingTo("0.00");
        assertThat(summary.totalTransactions()).isZero();
    }

    @Test
    void getSummaryRejectsInvalidDateRange() {
        assertThatThrownBy(() -> dashboardService.getSummary(
                userA, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessage("startDate cannot be after endDate");
    }

    @Test
    void getCategorySummaryDelegatesTypeAndDatesAndHandlesEmpty() {
        List<CategorySummaryResponse> expected = List.of(
                new CategorySummaryResponse("Food", new BigDecimal("5000.00"), 8L),
                new CategorySummaryResponse("Travel", new BigDecimal("3000.00"), 4L)
        );
        when(transactionRepository.aggregateCategorySummary("user-a", TransactionType.EXPENSE, null, null))
                .thenReturn(expected);

        List<CategorySummaryResponse> result =
                dashboardService.getCategorySummary(userA, TransactionType.EXPENSE, null, null);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).category()).isEqualTo("Food");

        when(transactionRepository.aggregateCategorySummary("user-a", TransactionType.INCOME, null, null))
                .thenReturn(List.of());
        assertThat(dashboardService.getCategorySummary(userA, TransactionType.INCOME, null, null)).isEmpty();
    }

    @Test
    void getMonthlySummaryConvertsYearToFullYearBoundsAndValidatesConflicts() {
        LocalDate jan1 = LocalDate.of(2026, 1, 1);
        LocalDate dec31 = LocalDate.of(2026, 12, 31);
        List<MonthlySummaryResponse> expected = List.of(
                new MonthlySummaryResponse("2026-01", new BigDecimal("25000.00"), new BigDecimal("12000.00")),
                new MonthlySummaryResponse("2026-02", new BigDecimal("30000.00"), new BigDecimal("15000.00"))
        );
        when(transactionRepository.aggregateMonthlySummary("user-a", jan1, dec31)).thenReturn(expected);

        List<MonthlySummaryResponse> result = dashboardService.getMonthlySummary(userA, 2026, null, null);

        assertThat(result).hasSize(2);
        verify(transactionRepository).aggregateMonthlySummary("user-a", jan1, dec31);

        assertThatThrownBy(() -> dashboardService.getMonthlySummary(userA, 2026, jan1, dec31))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessage("Cannot combine year parameter with startDate or endDate");

        assertThatThrownBy(() -> dashboardService.getMonthlySummary(userA, 1800, null, null))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessage("Year must be between 1900 and 9999");
    }
}
