package com.personalfinance.tracker.repository;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.project;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;

import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.dto.dashboard.DashboardSummaryResponse;
import com.personalfinance.tracker.dto.dashboard.MonthlySummaryResponse;
import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.aggregation.ConvertOperators;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.aggregation.Fields;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

/**
 * MongoTemplate implementation for user-scoped transaction filtering and MongoDB analytics aggregations.
 */
public class TransactionRepositoryImpl implements TransactionRepositoryCustom {

    private static final BigDecimal ZERO_AMOUNT = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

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
        List<Criteria> criteriaList = buildBaseCriteria(userId, type, startDate, endDate);

        if (category != null && !category.isBlank()) {
            String exactPattern = "^" + Pattern.quote(category.trim()) + "$";
            criteriaList.add(Criteria.where("category").regex(exactPattern, "i"));
        }

        Query query = new Query(combineCriteria(criteriaList));
        if (sort != null) {
            query.with(sort);
        }

        return mongoTemplate.find(query, Transaction.class);
    }

    @Override
    public DashboardSummaryResponse aggregateDashboardSummary(
            String userId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        Criteria matchCriteria = combineCriteria(buildBaseCriteria(userId, null, startDate, endDate));

        Aggregation aggregation = newAggregation(
                match(matchCriteria),
                project("type")
                        .and(ConvertOperators.valueOf("amount").convertToDecimal()).as("decimalAmount"),
                group()
                        .sum(ConditionalOperators.when(Criteria.where("type").is(TransactionType.INCOME.name()))
                                .thenValueOf("decimalAmount")
                                .otherwise(0)).as("totalIncome")
                        .sum(ConditionalOperators.when(Criteria.where("type").is(TransactionType.EXPENSE.name()))
                                .thenValueOf("decimalAmount")
                                .otherwise(0)).as("totalExpense")
                        .count().as("totalTransactions")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, Transaction.class, Document.class);
        Document doc = results.getUniqueMappedResult();

        if (doc == null) {
            return new DashboardSummaryResponse(ZERO_AMOUNT, ZERO_AMOUNT, ZERO_AMOUNT, 0L, startDate, endDate);
        }

        BigDecimal totalIncome = toMoney(doc.get("totalIncome"));
        BigDecimal totalExpense = toMoney(doc.get("totalExpense"));
        BigDecimal balance = totalIncome.subtract(totalExpense).setScale(2, RoundingMode.HALF_UP);
        long totalTransactions = toLong(doc.get("totalTransactions"));

        return new DashboardSummaryResponse(
                totalIncome,
                totalExpense,
                balance,
                totalTransactions,
                startDate,
                endDate
        );
    }

    @Override
    public List<CategorySummaryResponse> aggregateCategorySummary(
            String userId,
            TransactionType type,
            LocalDate startDate,
            LocalDate endDate
    ) {
        Criteria matchCriteria = combineCriteria(buildBaseCriteria(userId, type, startDate, endDate));

        Aggregation aggregation = newAggregation(
                match(matchCriteria),
                project("category")
                        .and(ConvertOperators.valueOf("amount").convertToDecimal()).as("decimalAmount"),
                group("category")
                        .sum("decimalAmount").as("totalAmount")
                        .count().as("transactionCount"),
                project()
                        .and("_id").as("category")
                        .andInclude("totalAmount", "transactionCount"),
                sort(Sort.by(Sort.Direction.DESC, "totalAmount").and(Sort.by(Sort.Direction.ASC, "category")))
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, Transaction.class, Document.class);
        return results.getMappedResults().stream()
                .map(doc -> new CategorySummaryResponse(
                        doc.getString("category"),
                        toMoney(doc.get("totalAmount")),
                        toLong(doc.get("transactionCount"))
                ))
                .toList();
    }

    @Override
    public List<MonthlySummaryResponse> aggregateMonthlySummary(
            String userId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        Criteria matchCriteria = combineCriteria(buildBaseCriteria(userId, null, startDate, endDate));

        Aggregation aggregation = newAggregation(
                match(matchCriteria),
                project("type")
                        .and(DateOperators.Year.yearOf("date")).as("year")
                        .and(DateOperators.Month.monthOf("date")).as("month")
                        .and(ConvertOperators.valueOf("amount").convertToDecimal()).as("decimalAmount"),
                group(Fields.fields("year", "month"))
                        .sum(ConditionalOperators.when(Criteria.where("type").is(TransactionType.INCOME.name()))
                                .thenValueOf("decimalAmount")
                                .otherwise(0)).as("totalIncome")
                        .sum(ConditionalOperators.when(Criteria.where("type").is(TransactionType.EXPENSE.name()))
                                .thenValueOf("decimalAmount")
                                .otherwise(0)).as("totalExpense"),
                sort(Sort.by(Sort.Direction.ASC, "_id.year", "_id.month"))
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, Transaction.class, Document.class);
        return results.getMappedResults().stream()
                .map(doc -> {
                    Document idDoc = doc.get("_id", Document.class);
                    int year = idDoc != null ? toInt(idDoc.get("year")) : 0;
                    int month = idDoc != null ? toInt(idDoc.get("month")) : 0;
                    String formattedMonth = String.format("%04d-%02d", year, month);
                    return new MonthlySummaryResponse(
                            formattedMonth,
                            toMoney(doc.get("totalIncome")),
                            toMoney(doc.get("totalExpense"))
                    );
                })
                .toList();
    }

    private List<Criteria> buildBaseCriteria(
            String userId,
            TransactionType type,
            LocalDate startDate,
            LocalDate endDate
    ) {
        List<Criteria> criteriaList = new ArrayList<>();
        criteriaList.add(Criteria.where("userId").is(userId));

        if (type != null) {
            criteriaList.add(Criteria.where("type").is(type));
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

        return criteriaList;
    }

    private Criteria combineCriteria(List<Criteria> criteriaList) {
        return criteriaList.size() == 1
                ? criteriaList.get(0)
                : new Criteria().andOperator(criteriaList);
    }

    private BigDecimal toMoney(Object value) {
        if (value == null) {
            return ZERO_AMOUNT;
        }
        if (value instanceof Decimal128 decimal128) {
            return decimal128.bigDecimalValue().setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal.setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return value != null ? Long.parseLong(value.toString()) : 0L;
    }

    private int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return value != null ? Integer.parseInt(value.toString()) : 0;
    }
}
