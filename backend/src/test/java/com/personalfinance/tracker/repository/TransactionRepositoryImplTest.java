package com.personalfinance.tracker.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.dto.dashboard.DashboardSummaryResponse;
import com.personalfinance.tracker.dto.dashboard.MonthlySummaryResponse;
import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import java.time.LocalDate;
import java.util.List;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.TypeBasedAggregationOperationContext;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.convert.QueryMapper;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.data.mongodb.core.query.Query;

@ExtendWith(MockitoExtension.class)
class TransactionRepositoryImplTest {

    @Mock
    private MongoTemplate mongoTemplate;

    private TransactionRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new TransactionRepositoryImpl(mongoTemplate);
    }

    @Test
    void findByFiltersBuildsUserScopedQueryWithAllCriteriaAndSort() {
        when(mongoTemplate.find(any(Query.class), eq(Transaction.class))).thenReturn(List.of());

        Sort sort = Sort.by(Sort.Direction.ASC, "date");
        repository.findByFilters(
                "user-1",
                TransactionType.EXPENSE,
                "Food",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 28),
                sort
        );

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(queryCaptor.capture(), eq(Transaction.class));

        Document queryDoc = queryCaptor.getValue().getQueryObject();
        Document sortDoc = queryCaptor.getValue().getSortObject();
        String serialized = queryDoc.toString();

        assertThat(serialized).contains("userId=user-1");
        assertThat(serialized).contains("type=EXPENSE");
        assertThat(serialized).contains("category");
        assertThat(serialized).contains("date");
        assertThat(sortDoc.getInteger("date")).isEqualTo(1);
    }

    @Test
    void aggregateDashboardSummaryMapsDecimal128AndHandlesEmptyResults() {
        Document summaryDoc = new Document()
                .append("totalIncome", Decimal128.parse("50000.00"))
                .append("totalExpense", Decimal128.parse("20000.00"))
                .append("totalTransactions", 25);
        AggregationResults<Document> nonEmptyResults = new AggregationResults<>(List.of(summaryDoc), new Document());

        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Transaction.class), eq(Document.class)))
                .thenReturn(nonEmptyResults);

        DashboardSummaryResponse response = repository.aggregateDashboardSummary(
                "user-1", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));

        assertThat(response.totalIncome()).isEqualByComparingTo("50000.00");
        assertThat(response.totalExpense()).isEqualByComparingTo("20000.00");
        assertThat(response.balance()).isEqualByComparingTo("30000.00");
        assertThat(response.totalTransactions()).isEqualTo(25L);

        AggregationResults<Document> emptyResults = new AggregationResults<>(List.of(), new Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Transaction.class), eq(Document.class)))
                .thenReturn(emptyResults);

        DashboardSummaryResponse emptySummary = repository.aggregateDashboardSummary("user-1", null, null);
        assertThat(emptySummary.totalIncome()).isEqualByComparingTo("0.00");
        assertThat(emptySummary.totalExpense()).isEqualByComparingTo("0.00");
        assertThat(emptySummary.balance()).isEqualByComparingTo("0.00");
        assertThat(emptySummary.totalTransactions()).isZero();
    }

    @Test
    void aggregateCategorySummaryMapsResultsAndAppliesUserMatchPipeline() {
        Document foodDoc = new Document()
                .append("category", "Food")
                .append("totalAmount", Decimal128.parse("5000.00"))
                .append("transactionCount", 8);
        AggregationResults<Document> results = new AggregationResults<>(List.of(foodDoc), new Document());

        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Transaction.class), eq(Document.class)))
                .thenReturn(results);

        List<CategorySummaryResponse> categories = repository.aggregateCategorySummary(
                "user-1", TransactionType.EXPENSE, null, null);

        ArgumentCaptor<Aggregation> aggCaptor = ArgumentCaptor.forClass(Aggregation.class);
        verify(mongoTemplate).aggregate(aggCaptor.capture(), eq(Transaction.class), eq(Document.class));

        String pipelineStr = aggCaptor.getValue().toString();
        assertThat(pipelineStr).contains("user-1");
        assertThat(pipelineStr).contains("EXPENSE");
        assertThat(categories).hasSize(1);
        assertThat(categories.get(0).category()).isEqualTo("Food");
        assertThat(categories.get(0).totalAmount()).isEqualByComparingTo("5000.00");
        assertThat(categories.get(0).transactionCount()).isEqualTo(8L);
    }

    @Test
    void aggregateMonthlySummarySeparatesYearsAndFormatsYearMonth() {
        Document jan2025 = new Document()
                .append("_id", new Document("year", 2025).append("month", 1))
                .append("totalIncome", Decimal128.parse("10000.00"))
                .append("totalExpense", Decimal128.parse("4000.00"));
        Document jan2026 = new Document()
                .append("_id", new Document("year", 2026).append("month", 1))
                .append("totalIncome", Decimal128.parse("25000.00"))
                .append("totalExpense", Decimal128.parse("12000.00"));

        AggregationResults<Document> results = new AggregationResults<>(List.of(jan2025, jan2026), new Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Transaction.class), eq(Document.class)))
                .thenReturn(results);

        List<MonthlySummaryResponse> monthly = repository.aggregateMonthlySummary("user-1", null, null);

        assertThat(monthly).hasSize(2);
        assertThat(monthly.get(0).month()).isEqualTo("2025-01");
        assertThat(monthly.get(0).totalIncome()).isEqualByComparingTo("10000.00");
        assertThat(monthly.get(1).month()).isEqualTo("2026-01");
        assertThat(monthly.get(1).totalIncome()).isEqualByComparingTo("25000.00");
    }

    @Test
    void aggregationsSerializeToValidMongoPipelines() {
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Transaction.class), eq(Document.class)))
                .thenReturn(new AggregationResults<>(List.of(), new Document()));

        repository.aggregateDashboardSummary("user-1", null, null);
        repository.aggregateCategorySummary("user-1", TransactionType.EXPENSE, null, null);
        repository.aggregateMonthlySummary("user-1", null, null);

        ArgumentCaptor<Aggregation> captor = ArgumentCaptor.forClass(Aggregation.class);
        verify(mongoTemplate, org.mockito.Mockito.times(3))
                .aggregate(captor.capture(), eq(Transaction.class), eq(Document.class));

        MongoMappingContext mappingContext = new MongoMappingContext();
        MappingMongoConverter converter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, mappingContext);
        converter.afterPropertiesSet();
        mappingContext.setSimpleTypeHolder(converter.getCustomConversions().getSimpleTypeHolder());
        TypeBasedAggregationOperationContext aggContext = new TypeBasedAggregationOperationContext(
                Transaction.class, mappingContext, new QueryMapper(converter));

        for (Aggregation aggregation : captor.getAllValues()) {
            List<Document> stages = aggregation.toPipeline(aggContext);
            assertThat(stages).isNotEmpty();
            String json = stages.stream().map(Document::toJson).toList().toString();
            assertThat(json).contains("\"$toDecimal\": \"$amount\"");
        }
    }
}
