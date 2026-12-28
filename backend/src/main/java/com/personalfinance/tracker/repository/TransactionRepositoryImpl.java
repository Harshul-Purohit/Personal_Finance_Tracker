package com.personalfinance.tracker.repository;

import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

/**
 * MongoTemplate implementation for dynamic, user-scoped transaction filtering and sorting.
 */
public class TransactionRepositoryImpl implements TransactionRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public TransactionRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<Transaction> findByFilters(
            String userId,
            TransactionType type,
            String category,
            LocalDate startDate,
            LocalDate endDate,
            Sort sort
    ) {
        List<Criteria> criteriaList = new ArrayList<>();
        criteriaList.add(Criteria.where("userId").is(userId));

        if (type != null) {
            criteriaList.add(Criteria.where("type").is(type));
        }

        if (category != null && !category.isBlank()) {
            String exactPattern = "^" + Pattern.quote(category.trim()) + "$";
            criteriaList.add(Criteria.where("category").regex(exactPattern, "i"));
        }

        if (startDate != null || endDate != null) {
            Criteria dateCriteria = Criteria.where("date");
            if (startDate != null) {
                dateCriteria = dateCriteria.gte(startDate);
            }
            if (endDate != null) {
                dateCriteria = dateCriteria.lte(endDate);
            }
            criteriaList.add(dateCriteria);
        }

        Query query = new Query(new Criteria().andOperator(criteriaList));
        if (sort != null) {
            query.with(sort);
        }

        return mongoTemplate.find(query, Transaction.class);
    }
}
