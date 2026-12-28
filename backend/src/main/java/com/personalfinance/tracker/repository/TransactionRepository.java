package com.personalfinance.tracker.repository;

import com.personalfinance.tracker.model.Transaction;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Spring Data MongoDB repository for {@link Transaction} documents.
 * All lookup and deletion methods enforce user ownership via {@code userId}.
 */
public interface TransactionRepository extends MongoRepository<Transaction, String>, TransactionRepositoryCustom {

    List<Transaction> findByUserIdOrderByDateDescCreatedAtDesc(String userId);

    Optional<Transaction> findByIdAndUserId(String id, String userId);

    long deleteByIdAndUserId(String id, String userId);
}
