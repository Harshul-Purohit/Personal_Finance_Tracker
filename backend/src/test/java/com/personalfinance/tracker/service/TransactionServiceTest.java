package com.personalfinance.tracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.personalfinance.tracker.dto.TransactionRequest;
import com.personalfinance.tracker.dto.TransactionResponse;
import com.personalfinance.tracker.exception.InvalidTransactionException;
import com.personalfinance.tracker.exception.TransactionNotFoundException;
import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    private TransactionService transactionService;
    private AuthenticatedUser userA;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(transactionRepository);
        User domainUser = new User("User A", "a@example.com", "hash", Instant.now(), Instant.now());
        domainUser.setId("user-a");
        userA = new AuthenticatedUser(domainUser);
    }

    @Test
    void createIncomeTransactionAssignsAuthenticatedOwnerAndSaves() {
        TransactionRequest request = new TransactionRequest(
                TransactionType.INCOME,
                new BigDecimal("3500.00"),
                "  Salary ",
                " Monthly payroll ",
                LocalDate.of(2026, 12, 1)
        );
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId("tx-1");
            return tx;
        });

        TransactionResponse response = transactionService.createTransaction(request, userA);

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        Transaction saved = captor.getValue();

        assertThat(saved.getUserId()).isEqualTo("user-a");
        assertThat(saved.getType()).isEqualTo(TransactionType.INCOME);
        assertThat(saved.getAmount()).isEqualByComparingTo("3500.00");
        assertThat(saved.getCategory()).isEqualTo("Salary");
        assertThat(saved.getNote()).isEqualTo("Monthly payroll");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();

        assertThat(response.id()).isEqualTo("tx-1");
        assertThat(response.type()).isEqualTo(TransactionType.INCOME);
    }

    @Test
    void createExpenseTransactionSavesSuccessfully() {
        TransactionRequest request = new TransactionRequest(
                TransactionType.EXPENSE,
                new BigDecimal("45.75"),
                "Food",
                null,
                LocalDate.of(2026, 12, 28)
        );
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId("tx-2");
            return tx;
        });

        TransactionResponse response = transactionService.createTransaction(request, userA);

        assertThat(response.id()).isEqualTo("tx-2");
        assertThat(response.type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(response.amount()).isEqualByComparingTo("45.75");
    }

    @Test
    void getAllTransactionsQueriesOnlyAuthenticatedUser() {
        Transaction tx = new Transaction(
                "user-a", TransactionType.EXPENSE, new BigDecimal("20.00"), "Coffee", null,
                LocalDate.of(2026, 12, 28), Instant.now(), Instant.now());
        tx.setId("tx-1");
        when(transactionRepository.findByUserIdOrderByDateDescCreatedAtDesc("user-a"))
                .thenReturn(List.of(tx));

        List<TransactionResponse> results = transactionService.getAllTransactions(userA);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).id()).isEqualTo("tx-1");
        verify(transactionRepository).findByUserIdOrderByDateDescCreatedAtDesc("user-a");
    }

    @Test
    void getTransactionByIdThrowsWhenNotOwnedOrMissing() {
        when(transactionRepository.findByIdAndUserId("tx-missing", "user-a"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.getTransactionById("tx-missing", userA))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    @Test
    void updateTransactionPreservesOwnerAndCreatedAt() {
        Instant originalCreatedAt = Instant.parse("2026-12-01T10:00:00Z");
        Transaction existing = new Transaction(
                "user-a", TransactionType.EXPENSE, new BigDecimal("40.00"), "Food", "Lunch",
                LocalDate.of(2026, 12, 10), originalCreatedAt, originalCreatedAt);
        existing.setId("tx-1");

        when(transactionRepository.findByIdAndUserId("tx-1", "user-a")).thenReturn(Optional.of(existing));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionRequest updateRequest = new TransactionRequest(
                TransactionType.EXPENSE,
                new BigDecimal("55.25"),
                "Dining",
                "Updated dinner",
                LocalDate.of(2026, 12, 11)
        );

        TransactionResponse updated = transactionService.updateTransaction("tx-1", updateRequest, userA);

        assertThat(updated.amount()).isEqualByComparingTo("55.25");
        assertThat(updated.category()).isEqualTo("Dining");
        assertThat(updated.createdAt()).isEqualTo(originalCreatedAt);
        assertThat(updated.updatedAt()).isAfter(originalCreatedAt);
        assertThat(existing.getUserId()).isEqualTo("user-a");
    }

    @Test
    void deleteTransactionDeletesOwnedAndThrowsWhenMissing() {
        when(transactionRepository.deleteByIdAndUserId("tx-1", "user-a")).thenReturn(1L);
        when(transactionRepository.deleteByIdAndUserId("tx-missing", "user-a")).thenReturn(0L);

        transactionService.deleteTransaction("tx-1", userA);
        verify(transactionRepository).deleteByIdAndUserId("tx-1", "user-a");

        assertThatThrownBy(() -> transactionService.deleteTransaction("tx-missing", userA))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    @Test
    void filterTransactionsValidatesDateRangeAndSortOptions() {
        assertThatThrownBy(() -> transactionService.filterTransactions(
                userA, null, null, LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 1), null, null))
                .isInstanceOf(InvalidTransactionException.class)
                .hasMessage("startDate cannot be after endDate");

        assertThatThrownBy(() -> transactionService.filterTransactions(
                userA, null, null, null, null, "userId", "asc"))
                .isInstanceOf(InvalidTransactionException.class);

        assertThatThrownBy(() -> transactionService.filterTransactions(
                userA, null, null, null, null, "date", "sideways"))
                .isInstanceOf(InvalidTransactionException.class);

        when(transactionRepository.findByFilters(
                eq("user-a"),
                eq(TransactionType.EXPENSE),
                eq("Food"),
                eq(LocalDate.of(2026, 12, 1)),
                eq(LocalDate.of(2026, 12, 28)),
                any(Sort.class)))
                .thenReturn(List.of());

        List<TransactionResponse> results = transactionService.filterTransactions(
                userA,
                TransactionType.EXPENSE,
                "Food",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 28),
                "amount",
                "asc"
        );

        assertThat(results).isEmpty();
    }
}
