package com.personalfinance.tracker.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.config.SecurityConfig;
import com.personalfinance.tracker.dto.TransactionRequest;
import com.personalfinance.tracker.dto.TransactionResponse;
import com.personalfinance.tracker.exception.GlobalExceptionHandler;
import com.personalfinance.tracker.exception.TransactionNotFoundException;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.UserRepository;
import com.personalfinance.tracker.security.AuthenticatedUser;
import com.personalfinance.tracker.security.CustomUserDetailsService;
import com.personalfinance.tracker.security.JwtAuthenticationFilter;
import com.personalfinance.tracker.security.JwtService;
import com.personalfinance.tracker.security.RestAccessDeniedHandler;
import com.personalfinance.tracker.security.RestAuthenticationEntryPoint;
import com.personalfinance.tracker.service.TransactionService;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TransactionController.class)
@Import({
        SecurityConfig.class,
        JwtService.class,
        CustomUserDetailsService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TransactionService transactionService;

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
        mockMvc.perform(get("/api/transactions")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/transactions/tx-1")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/transactions/tx-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/transactions/tx-1")).andExpect(status().isUnauthorized());
    }

    @Test
    void createTransactionReturnsCreatedAndValidatesBody() throws Exception {
        TransactionResponse created = new TransactionResponse(
                "tx-1",
                TransactionType.EXPENSE,
                new BigDecimal("450.00"),
                "Food",
                "Dinner",
                LocalDate.of(2026, 12, 28),
                Instant.now(),
                Instant.now()
        );
        when(transactionService.createTransaction(any(TransactionRequest.class), any(AuthenticatedUser.class)))
                .thenReturn(created);

        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "EXPENSE",
                                  "amount": 450.00,
                                  "category": "Food",
                                  "note": "Dinner",
                                  "date": "2026-12-28"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("tx-1"))
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.amount").value(450.00))
                .andExpect(jsonPath("$.category").value("Food"));

        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "EXPENSE",
                                  "amount": 0,
                                  "category": "",
                                  "date": "2026-12-28"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists())
                .andExpect(jsonPath("$.fieldErrors.category").exists());
    }

    @Test
    void getTransactionsSupportsDefaultAndFilteredQueries() throws Exception {
        TransactionResponse item = new TransactionResponse(
                "tx-1", TransactionType.EXPENSE, new BigDecimal("120.00"), "Food", null,
                LocalDate.of(2026, 12, 28), Instant.now(), Instant.now());

        when(transactionService.getAllTransactions(any(AuthenticatedUser.class)))
                .thenReturn(List.of(item));
        when(transactionService.filterTransactions(
                any(AuthenticatedUser.class),
                eq(TransactionType.EXPENSE),
                eq("Food"),
                eq(LocalDate.of(2026, 12, 1)),
                eq(LocalDate.of(2026, 12, 28)),
                eq("date"),
                eq("asc")))
                .thenReturn(List.of(item));

        mockMvc.perform(get("/api/transactions")
                        .header("Authorization", "Bearer " + validToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("tx-1"));

        mockMvc.perform(get("/api/transactions")
                        .header("Authorization", "Bearer " + validToken)
                        .param("type", "EXPENSE")
                        .param("category", "Food")
                        .param("startDate", "2026-12-01")
                        .param("endDate", "2026-12-28")
                        .param("sortBy", "date")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Food"));

        mockMvc.perform(get("/api/transactions")
                        .header("Authorization", "Bearer " + validToken)
                        .param("type", "INVALID_TYPE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'type'"));
    }

    @Test
    void getUpdateAndDeleteHandleSuccessAndNotFound() throws Exception {
        TransactionResponse updated = new TransactionResponse(
                "tx-1", TransactionType.INCOME, new BigDecimal("900.00"), "Freelance", "Project",
                LocalDate.of(2026, 12, 28), Instant.now(), Instant.now());

        when(transactionService.getTransactionById(eq("tx-1"), any(AuthenticatedUser.class)))
                .thenReturn(updated);
        when(transactionService.getTransactionById(eq("missing"), any(AuthenticatedUser.class)))
                .thenThrow(new TransactionNotFoundException("Transaction not found"));

        when(transactionService.updateTransaction(eq("tx-1"), any(TransactionRequest.class), any(AuthenticatedUser.class)))
                .thenReturn(updated);
        doThrow(new TransactionNotFoundException("Transaction not found"))
                .when(transactionService).deleteTransaction(eq("missing"), any(AuthenticatedUser.class));

        mockMvc.perform(get("/api/transactions/tx-1").header("Authorization", "Bearer " + validToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("tx-1"));

        mockMvc.perform(get("/api/transactions/missing").header("Authorization", "Bearer " + validToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/transactions/tx-1")
                        .header("Authorization", "Bearer " + validToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "INCOME",
                                  "amount": 900.00,
                                  "category": "Freelance",
                                  "note": "Project",
                                  "date": "2026-12-28"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Freelance"));

        mockMvc.perform(delete("/api/transactions/tx-1").header("Authorization", "Bearer " + validToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/transactions/missing").header("Authorization", "Bearer " + validToken))
                .andExpect(status().isNotFound());
    }
}
