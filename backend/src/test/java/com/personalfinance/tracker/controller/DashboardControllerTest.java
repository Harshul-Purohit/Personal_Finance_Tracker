package com.personalfinance.tracker.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.config.SecurityConfig;
import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.dto.dashboard.DashboardSummaryResponse;
import com.personalfinance.tracker.dto.dashboard.MonthlySummaryResponse;
import com.personalfinance.tracker.exception.GlobalExceptionHandler;
import com.personalfinance.tracker.exception.InvalidTransactionException;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.UserRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import com.personalfinance.tracker.security.CustomUserDetailsService;
import com.personalfinance.tracker.security.JwtAuthenticationFilter;
import com.personalfinance.tracker.security.JwtService;
import com.personalfinance.tracker.security.RestAccessDeniedHandler;
import com.personalfinance.tracker.security.RestAuthenticationEntryPoint;
import com.personalfinance.tracker.service.DashboardService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DashboardController.class)
@Import({
        SecurityConfig.class,
        JwtService.class,
        CustomUserDetailsService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private UserRepository userRepository;

    private String validToken;

    @BeforeEach
    void setUpAuth() {
        User user = new User("Test User", "test@example.com", "hash", Instant.now(), Instant.now());
        user.setId("user-1");
        validToken = jwtService.generateToken(new AuthenticatedUser(user));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard/categories")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard/monthly")).andExpect(status().isUnauthorized());
    }

    @Test
    void getSummaryReturnsAggregatedTotalsAndValidatesDates() throws Exception {
        when(dashboardService.getSummary(any(AuthenticatedUser.class), eq(null), eq(null)))
                .thenReturn(new DashboardSummaryResponse(
                        new BigDecimal("50000.00"),
                        new BigDecimal("20000.00"),
                        new BigDecimal("30000.00"),
                        25L,
                        null,
                        null
                ));

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + validToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(50000.00))
                .andExpect(jsonPath("$.totalExpense").value(20000.00))
                .andExpect(jsonPath("$.balance").value(30000.00))
                .andExpect(jsonPath("$.totalTransactions").value(25));

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + validToken)
                        .param("startDate", "bad-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'startDate'"));
    }

    @Test
    void getCategorySummarySupportsTypeAndRejectsInvalidType() throws Exception {
        when(dashboardService.getCategorySummary(
                any(AuthenticatedUser.class),
                eq(TransactionType.EXPENSE),
                eq(LocalDate.of(2026, 1, 1)),
                eq(LocalDate.of(2026, 12, 31))))
                .thenReturn(List.of(new CategorySummaryResponse("Food", new BigDecimal("5000.00"), 8L)));

        mockMvc.perform(get("/api/dashboard/categories")
                        .header("Authorization", "Bearer " + validToken)
                        .param("type", "EXPENSE")
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Food"))
                .andExpect(jsonPath("$[0].totalAmount").value(5000.00))
                .andExpect(jsonPath("$[0].transactionCount").value(8));

        mockMvc.perform(get("/api/dashboard/categories")
                        .header("Authorization", "Bearer " + validToken)
                        .param("type", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'type'"));
    }

    @Test
    void getMonthlySummaryReturnsChronologicalDataAndHandlesBadRange() throws Exception {
        when(dashboardService.getMonthlySummary(any(AuthenticatedUser.class), eq(2026), eq(null), eq(null)))
                .thenReturn(List.of(
                        new MonthlySummaryResponse("2026-01", new BigDecimal("25000.00"), new BigDecimal("12000.00")),
                        new MonthlySummaryResponse("2026-02", new BigDecimal("30000.00"), new BigDecimal("15000.00"))
                ));
        when(dashboardService.getMonthlySummary(
                any(AuthenticatedUser.class),
                eq(null),
                eq(LocalDate.of(2026, 12, 1)),
                eq(LocalDate.of(2026, 1, 1))))
                .thenThrow(new InvalidTransactionException("startDate cannot be after endDate"));

        mockMvc.perform(get("/api/dashboard/monthly")
                        .header("Authorization", "Bearer " + validToken)
                        .param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].month").value("2026-01"))
                .andExpect(jsonPath("$[0].totalIncome").value(25000.00))
                .andExpect(jsonPath("$[1].month").value("2026-02"));

        mockMvc.perform(get("/api/dashboard/monthly")
                        .header("Authorization", "Bearer " + validToken)
                        .param("startDate", "2026-12-01")
                        .param("endDate", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("startDate cannot be after endDate"));
    }
}
