package com.personalfinance.tracker.service;

import com.personalfinance.tracker.dto.DatabaseHealthResponse;
import com.personalfinance.tracker.dto.HealthResponse;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

/**
 * Provides application liveness details and real MongoDB connectivity checks.
 */
@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    private final MongoTemplate mongoTemplate;

    public HealthService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public HealthResponse getApplicationHealth() {
        return new HealthResponse("UP", "Personal Finance Tracker backend is running");
    }

    public DatabaseHealthResponse checkDatabaseHealth() {
        try {
            Document result = mongoTemplate.executeCommand(new Document("ping", 1));
            Object okValue = result != null ? result.get("ok") : null;
            if (okValue instanceof Number number && number.doubleValue() == 1.0d) {
                return new DatabaseHealthResponse("UP", "mongodb", "MongoDB connection is healthy");
            }
            log.warn("MongoDB ping command returned unexpected result: {}", result);
        } catch (RuntimeException ex) {
            log.warn("MongoDB connectivity check failed: {}", ex.getClass().getSimpleName());
        }

        return new DatabaseHealthResponse("DOWN", "mongodb", "MongoDB connection is unavailable");
    }
}
