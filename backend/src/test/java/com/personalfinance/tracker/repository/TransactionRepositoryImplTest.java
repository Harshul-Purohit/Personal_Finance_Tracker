package com.personalfinance.tracker.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import java.time.LocalDate;
import java.util.List;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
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
        when(mongoTemplate.find(org.mockito.ArgumentMatchers.any(Query.class), eq(Transaction.class)))
                .thenReturn(List.of());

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
}
