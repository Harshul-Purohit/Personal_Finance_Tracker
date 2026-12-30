package com.personalfinance.tracker.service;

import com.personalfinance.tracker.dto.TransactionRequest;
import com.personalfinance.tracker.dto.TransactionResponse;
import com.personalfinance.tracker.exception.InvalidCredentialsException;
import com.personalfinance.tracker.exception.InvalidTransactionException;
import com.personalfinance.tracker.exception.TransactionNotFoundException;
import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * Business logic for user-owned income and expense transactions, filtering, and sorting.
 */
@Service
public class TransactionService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("date", "amount", "category", "createdAt");

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public TransactionResponse createTransaction(TransactionRequest request, AuthenticatedUser authenticatedUser) {
        String userId = requireUserId(authenticatedUser);
        validatePositiveAmount(request.amount());

        Instant now = Instant.now();
        Transaction transaction = new Transaction(
                userId,
                request.type(),
                normalizeMoney(request.amount()),
                request.category(),
                request.note(),
                request.date(),
                now,
                now
        );

        Transaction saved = transactionRepository.save(transaction);
        return TransactionResponse.from(saved);
    }

    public List<TransactionResponse> getAllTransactions(AuthenticatedUser authenticatedUser) {
        String userId = requireUserId(authenticatedUser);
        return transactionRepository.findByUserIdOrderByDateDescCreatedAtDesc(userId)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    public List<TransactionResponse> filterTransactions(
            AuthenticatedUser authenticatedUser,
            TransactionType type,
            String category,
            LocalDate startDate,
            LocalDate endDate,
            String sortBy,
            String sortDir
    ) {
        String userId = requireUserId(authenticatedUser);

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new InvalidTransactionException("startDate cannot be after endDate");
        }

        Sort sort = buildValidatedSort(sortBy, sortDir);

        return transactionRepository.findByFilters(userId, type, category, startDate, endDate, sort)
                .stream()
                .map(TransactionResponse::from)
                .toList();
    }

    public TransactionResponse getTransactionById(String id, AuthenticatedUser authenticatedUser) {
        String userId = requireUserId(authenticatedUser);
        String transactionId = requireTransactionId(id);

        Transaction transaction = transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found"));
        return TransactionResponse.from(transaction);
    }

    public TransactionResponse updateTransaction(
            String id,
            TransactionRequest request,
            AuthenticatedUser authenticatedUser
    ) {
        String userId = requireUserId(authenticatedUser);
        String transactionId = requireTransactionId(id);
        validatePositiveAmount(request.amount());

        Transaction existing = transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found"));

        existing.setType(request.type());
        existing.setAmount(normalizeMoney(request.amount()));
        existing.setCategory(request.category());
        existing.setNote(request.note());
        existing.setDate(request.date());
        existing.setUpdatedAt(Instant.now());

        Transaction saved = transactionRepository.save(existing);
        return TransactionResponse.from(saved);
    }

    public void deleteTransaction(String id, AuthenticatedUser authenticatedUser) {
        String userId = requireUserId(authenticatedUser);
        String transactionId = requireTransactionId(id);

        long deletedCount = transactionRepository.deleteByIdAndUserId(transactionId, userId);
        if (deletedCount == 0) {
            throw new TransactionNotFoundException("Transaction not found");
        }
    }

    private String requireUserId(AuthenticatedUser authenticatedUser) {
        if (authenticatedUser == null || authenticatedUser.getId() == null || authenticatedUser.getId().isBlank()) {
            throw new InvalidCredentialsException("Authentication is required");
        }
        return authenticatedUser.getId();
    }

    private String requireTransactionId(String id) {
        if (id == null || id.isBlank()) {
            throw new InvalidTransactionException("Transaction ID is required");
        }
        return id.trim();
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException("Amount must be greater than zero");
        }
    }

    private BigDecimal normalizeMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private Sort buildValidatedSort(String sortBy, String sortDir) {
        String resolvedField = (sortBy == null || sortBy.isBlank()) ? "date" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(resolvedField)) {
            throw new InvalidTransactionException(
                    "Invalid sortBy field. Allowed values: date, amount, category, createdAt"
            );
        }

        String resolvedDir = (sortDir == null || sortDir.isBlank())
                ? "desc"
                : sortDir.trim().toLowerCase(Locale.ROOT);
        Sort.Direction direction;
        if ("asc".equals(resolvedDir)) {
            direction = Sort.Direction.ASC;
        } else if ("desc".equals(resolvedDir)) {
            direction = Sort.Direction.DESC;
        } else {
            throw new InvalidTransactionException("Invalid sortDir. Allowed values: asc, desc");
        }

        return Sort.by(direction, resolvedField).and(Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
