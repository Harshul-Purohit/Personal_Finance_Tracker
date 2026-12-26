package com.personalfinance.tracker.controller;

import com.personalfinance.tracker.dto.DatabaseHealthResponse;
import com.personalfinance.tracker.dto.HealthResponse;
import com.personalfinance.tracker.service.HealthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes lightweight health-check endpoints for the backend and MongoDB connectivity.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<HealthResponse> getHealth() {
        return ResponseEntity.ok(healthService.getApplicationHealth());
    }

    @GetMapping("/db")
    public ResponseEntity<DatabaseHealthResponse> getDatabaseHealth() {
        DatabaseHealthResponse response = healthService.checkDatabaseHealth();
        HttpStatus status = "UP".equals(response.status())
                ? HttpStatus.OK
                : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(response);
    }
}
