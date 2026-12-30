package com.personalfinance.tracker.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.config.SecurityConfig;
import com.personalfinance.tracker.dto.budget.BudgetRequest;
import com.personalfinance.tracker.dto.budget.BudgetResponse;
import com.personalfinance.tracker.dto.budget.BudgetStatusResponse;
import com.personalfinance.tracker.exception.BudgetNotFoundException;
import com.personalfinance.tracker.exception.DuplicateBudgetException;
import com.personalfinance.tracker.exception.GlobalExceptionHandler;
import com.personalfinance.tracker.model.BudgetStatus;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.UserRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import com.personalfinance.tracker.security.CustomUserDetailsService;
import com.personalfinance.tracker.security.JwtAuthenticationFilter;
import com.personalfinance.tracker.security.JwtService;
import com.personalfinance.tracker.security.RestAccessDeniedHandler;
import com.personalfinance.tracker.security.RestAuthenticationEntryPoint;
import com.personalfinance.tracker.service.BudgetService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BudgetController.class)
@Import({
        SecurityConfig.class,
        JwtService.class,
        CustomUserDetailsService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class BudgetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private BudgetService budgetService;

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
        mockMvc.perform(get("/api/budgets")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/budgets/status")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createBudgetReturnsCreatedAndValidatesPayload() throws Exception {
        Instant now = Instant.now();
        when(budgetService.createBudget(any(BudgetRequest.class), any(AuthenticatedUser.class)))
                .thenReturn(new BudgetResponse(
                        "b-1", "Food", new BigDecimal("10000.00"), 1, 2027, now, now
                ));

        mockMvc.perform(post("/api/budgets")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "Food",
                                  "monthlyLimit": 10000.00,
                                  "month": 1,
                                  "year": 2027
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("b-1"))
                .andExpect(jsonPath("$.category").value("Food"))
                .andExpect(jsonPath("$.monthlyLimit").value(10000.00))
                .andExpect(jsonPath("$.month").value(1))
                .andExpect(jsonPath("$.year").value(2027));

        mockMvc.perform(post("/api/budgets")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "",
                                  "monthlyLimit": 0,
                                  "month": 15,
                                  "year": 1800
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.category").exists())
                .andExpect(jsonPath("$.fieldErrors.monthlyLimit").exists())
                .andExpect(jsonPath("$.fieldErrors.month").exists())
                .andExpect(jsonPath("$.fieldErrors.year").exists());
    }

    @Test
    void createDuplicateBudgetReturnsConflict() throws Exception {
        when(budgetService.createBudget(any(BudgetRequest.class), any(AuthenticatedUser.class)))
                .thenThrow(new DuplicateBudgetException("A budget already exists for this category, month, and year"));

        mockMvc.perform(post("/api/budgets")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "Food",
                                  "monthlyLimit": 10000.00,
                                  "month": 1,
                                  "year": 2027
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A budget already exists for this category, month, and year"));
    }

    @Test
    void getBudgetStatusReturnsCalculatedMetrics() throws Exception {
        when(budgetService.getBudgetStatus(any(AuthenticatedUser.class), eq(1), eq(2027)))
                .thenReturn(List.of(new BudgetStatusResponse(
                        "b-1",
                        "Food",
                        new BigDecimal("10000.00"),
                        new BigDecimal("7500.00"),
                        new BigDecimal("2500.00"),
                        new BigDecimal("75.00"),
                        BudgetStatus.UNDER_BUDGET,
                        1,
                        2027
                )));

        mockMvc.perform(get("/api/budgets/status")
                        .header("Authorization", "Bearer " + validToken)
                        .param("month", "1")
                        .param("year", "2027"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].budgetId").value("b-1"))
                .andExpect(jsonPath("$[0].spentAmount").value(7500.00))
                .andExpect(jsonPath("$[0].remainingAmount").value(2500.00))
                .andExpect(jsonPath("$[0].utilizationPercentage").value(75.00))
                .andExpect(jsonPath("$[0].status").value("UNDER_BUDGET"));
    }

    @Test
    void updateAndDeleteReturnExpectedStatusesAndHandleNotFound() throws Exception {
        Instant now = Instant.now();
        when(budgetService.updateBudget(eq("b-1"), any(BudgetRequest.class), any(AuthenticatedUser.class)))
                .thenReturn(new BudgetResponse(
                        "b-1", "Food", new BigDecimal("12000.00"), 1, 2027, now, now
                ));
        doNothing().when(budgetService).deleteBudget(eq("b-1"), any(AuthenticatedUser.class));
        when(budgetService.getBudgetById(eq("missing"), any(AuthenticatedUser.class)))
                .thenThrow(new BudgetNotFoundException("Budget not found"));

        mockMvc.perform(put("/api/budgets/b-1")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "Food",
                                  "monthlyLimit": 12000.00,
                                  "month": 1,
                                  "year": 2027
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyLimit").value(12000.00));

        mockMvc.perform(delete("/api/budgets/b-1")
                        .header("Authorization", "Bearer " + validToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/budgets/missing")
                        .header("Authorization", "Bearer " + validToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Budget not found"));
    }
}
