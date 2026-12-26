package com.personalfinance.tracker.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.dto.DatabaseHealthResponse;
import com.personalfinance.tracker.dto.HealthResponse;
import com.personalfinance.tracker.service.HealthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @Test
    void getHealthReturnsOkAndExpectedPayload() throws Exception {
        when(healthService.getApplicationHealth())
                .thenReturn(new HealthResponse("UP", "Personal Finance Tracker backend is running"));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.message").value("Personal Finance Tracker backend is running"));
    }

    @Test
    void getDatabaseHealthReturnsOkWhenUp() throws Exception {
        when(healthService.checkDatabaseHealth())
                .thenReturn(new DatabaseHealthResponse("UP", "mongodb", "MongoDB connection is healthy"));

        mockMvc.perform(get("/api/health/db"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("mongodb"))
                .andExpect(jsonPath("$.message").value("MongoDB connection is healthy"));
    }

    @Test
    void getDatabaseHealthReturnsServiceUnavailableWhenDown() throws Exception {
        when(healthService.checkDatabaseHealth())
                .thenReturn(new DatabaseHealthResponse("DOWN", "mongodb", "MongoDB connection is unavailable"));

        mockMvc.perform(get("/api/health/db"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.database").value("mongodb"))
                .andExpect(jsonPath("$.message").value("MongoDB connection is unavailable"));
    }
}
