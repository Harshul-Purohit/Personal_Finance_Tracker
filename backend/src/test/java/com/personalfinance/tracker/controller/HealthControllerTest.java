package com.personalfinance.tracker.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.config.SecurityConfig;
import com.personalfinance.tracker.dto.DatabaseHealthResponse;
import com.personalfinance.tracker.dto.HealthResponse;
import com.personalfinance.tracker.security.CustomUserDetailsService;
import com.personalfinance.tracker.security.JwtAuthenticationFilter;
import com.personalfinance.tracker.security.JwtService;
import com.personalfinance.tracker.security.RestAccessDeniedHandler;
import com.personalfinance.tracker.security.RestAuthenticationEntryPoint;
import com.personalfinance.tracker.service.HealthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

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
    void getDatabaseHealthRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/health/db"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    void getDatabaseHealthReturnsOkWhenUp() throws Exception {
        when(healthService.checkDatabaseHealth())
                .thenReturn(new DatabaseHealthResponse("UP", "mongodb", "MongoDB connection is healthy"));

        mockMvc.perform(get("/api/health/db").with(user("tester@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("mongodb"))
                .andExpect(jsonPath("$.message").value("MongoDB connection is healthy"));
    }

    @Test
    void getDatabaseHealthReturnsServiceUnavailableWhenDown() throws Exception {
        when(healthService.checkDatabaseHealth())
                .thenReturn(new DatabaseHealthResponse("DOWN", "mongodb", "MongoDB connection is unavailable"));

        mockMvc.perform(get("/api/health/db").with(user("tester@example.com")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.database").value("mongodb"))
                .andExpect(jsonPath("$.message").value("MongoDB connection is unavailable"));
    }
}
