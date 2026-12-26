package com.personalfinance.tracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.personalfinance.tracker.dto.DatabaseHealthResponse;
import com.personalfinance.tracker.dto.HealthResponse;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;

@ExtendWith(MockitoExtension.class)
class HealthServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;

    private HealthService healthService;

    @BeforeEach
    void setUp() {
        healthService = new HealthService(mongoTemplate);
    }

    @Test
    void getApplicationHealthReturnsExpectedStatusAndMessage() {
        HealthResponse response = healthService.getApplicationHealth();

        assertThat(response.status()).isEqualTo("UP");
        assertThat(response.message()).isEqualTo("Personal Finance Tracker backend is running");
    }

    @Test
    void checkDatabaseHealthReturnsUpWhenPingSucceeds() {
        when(mongoTemplate.executeCommand(any(Document.class)))
                .thenReturn(new Document("ok", 1.0d));

        DatabaseHealthResponse response = healthService.checkDatabaseHealth();

        assertThat(response.status()).isEqualTo("UP");
        assertThat(response.database()).isEqualTo("mongodb");
        assertThat(response.message()).isEqualTo("MongoDB connection is healthy");
    }

    @Test
    void checkDatabaseHealthReturnsDownWhenPingFails() {
        when(mongoTemplate.executeCommand(any(Document.class)))
                .thenThrow(new DataAccessResourceFailureException("Connection refused"));

        DatabaseHealthResponse response = healthService.checkDatabaseHealth();

        assertThat(response.status()).isEqualTo("DOWN");
        assertThat(response.database()).isEqualTo("mongodb");
        assertThat(response.message()).isEqualTo("MongoDB connection is unavailable");
    }

    @Test
    void checkDatabaseHealthReturnsDownWhenPingResultIsNotOk() {
        when(mongoTemplate.executeCommand(any(Document.class)))
                .thenReturn(new Document("ok", 0.0d));

        DatabaseHealthResponse response = healthService.checkDatabaseHealth();

        assertThat(response.status()).isEqualTo("DOWN");
        assertThat(response.database()).isEqualTo("mongodb");
        assertThat(response.message()).isEqualTo("MongoDB connection is unavailable");
    }
}
