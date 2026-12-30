package com.personalfinance.tracker;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.dto.dashboard.DashboardSummaryResponse;
import com.personalfinance.tracker.dto.dashboard.MonthlySummaryResponse;
import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Verifies end-to-end dashboard analytics ownership isolation across two authenticated users,
 * BigDecimal precision, date/year filtering, and regression across auth/health/transactions.
 */
@SpringBootTest
class DashboardOwnershipSecurityTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TransactionRepository transactionRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        Map<String, User> usersByEmail = new ConcurrentHashMap<>();
        Map<String, User> usersById = new ConcurrentHashMap<>();
        AtomicInteger userSeq = new AtomicInteger(1);

        when(userRepository.existsByEmail(any())).thenAnswer(inv -> usersByEmail.containsKey(inv.getArgument(0)));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                u.setId("user-" + userSeq.getAndIncrement());
            }
            usersByEmail.put(u.getEmail(), u);
            usersById.put(u.getId(), u);
            return u;
        });
        when(userRepository.findByEmail(any())).thenAnswer(inv -> Optional.ofNullable(usersByEmail.get(inv.getArgument(0))));
        when(userRepository.findById(any())).thenAnswer(inv -> Optional.ofNullable(usersById.get(inv.getArgument(0))));

        Map<String, Transaction> txStore = new ConcurrentHashMap<>();
        AtomicInteger txSeq = new AtomicInteger(1);

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            if (tx.getId() == null) {
                tx.setId("tx-" + txSeq.getAndIncrement());
            }
            txStore.put(tx.getId(), tx);
            return tx;
        });

        when(transactionRepository.findByUserIdOrderByDateDescCreatedAtDesc(any())).thenAnswer(inv -> {
            String userId = inv.getArgument(0);
            return txStore.values().stream()
                    .filter(tx -> userId.equals(tx.getUserId()))
                    .sorted(Comparator.comparing(Transaction::getDate).reversed())
                    .toList();
        });

        when(transactionRepository.aggregateDashboardSummary(any(), any(), any())).thenAnswer(inv -> {
            String userId = inv.getArgument(0);
            LocalDate startDate = inv.getArgument(1);
            LocalDate endDate = inv.getArgument(2);
            List<Transaction> matching = filterInMemory(txStore, userId, null, startDate, endDate);

            BigDecimal income = sumByType(matching, TransactionType.INCOME);
            BigDecimal expense = sumByType(matching, TransactionType.EXPENSE);
            BigDecimal balance = income.subtract(expense).setScale(2, RoundingMode.HALF_UP);
            return new DashboardSummaryResponse(income, expense, balance, matching.size(), startDate, endDate);
        });

        when(transactionRepository.aggregateCategorySummary(any(), any(), any(), any())).thenAnswer(inv -> {
            String userId = inv.getArgument(0);
            TransactionType type = inv.getArgument(1);
            LocalDate startDate = inv.getArgument(2);
            LocalDate endDate = inv.getArgument(3);
            List<Transaction> matching = filterInMemory(txStore, userId, type, startDate, endDate);

            return matching.stream()
                    .collect(Collectors.groupingBy(Transaction::getCategory))
                    .entrySet().stream()
                    .map(entry -> new CategorySummaryResponse(
                            entry.getKey(),
                            entry.getValue().stream()
                                    .map(Transaction::getAmount)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                                    .setScale(2, RoundingMode.HALF_UP),
                            entry.getValue().size()))
                    .sorted(Comparator.comparing(CategorySummaryResponse::totalAmount).reversed())
                    .toList();
        });

        when(transactionRepository.aggregateMonthlySummary(any(), any(), any())).thenAnswer(inv -> {
            String userId = inv.getArgument(0);
            LocalDate startDate = inv.getArgument(1);
            LocalDate endDate = inv.getArgument(2);
            List<Transaction> matching = filterInMemory(txStore, userId, null, startDate, endDate);

            return matching.stream()
                    .collect(Collectors.groupingBy(tx ->
                            String.format("%04d-%02d", tx.getDate().getYear(), tx.getDate().getMonthValue())))
                    .entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(entry -> new MonthlySummaryResponse(
                            entry.getKey(),
                            sumByType(entry.getValue(), TransactionType.INCOME),
                            sumByType(entry.getValue(), TransactionType.EXPENSE)))
                    .toList();
        });
    }

    private List<Transaction> filterInMemory(
            Map<String, Transaction> txStore,
            String userId,
            TransactionType type,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return txStore.values().stream()
                .filter(tx -> userId.equals(tx.getUserId()))
                .filter(tx -> type == null || tx.getType() == type)
                .filter(tx -> startDate == null || !tx.getDate().isBefore(startDate))
                .filter(tx -> endDate == null || !tx.getDate().isAfter(endDate))
                .toList();
    }

    private BigDecimal sumByType(List<Transaction> list, TransactionType type) {
        return list.stream()
                .filter(tx -> tx.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private String registerAndLogin(String name, String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","password":"StrongPassword123"}
                                """.formatted(name, email)))
                .andExpect(status().isCreated());

        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"StrongPassword123"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asString();
    }

    private void createTx(String token, String type, String amount, String category, String date) throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"%s","amount":%s,"category":"%s","date":"%s"}
                                """.formatted(type, amount, category, date)))
                .andExpect(status().isCreated());
    }

    @Test
    void enforcesUserIsolationAcrossDashboardApisAndPreservesRegressionEndpoints() throws Exception {
        // Regression: health endpoint remains public
        mockMvc.perform(get("/api/health")).andExpect(status().isOk());

        String tokenA = registerAndLogin("Alice", "alice@example.com");
        String tokenB = registerAndLogin("Bob", "bob@example.com");

        // Regression: /api/auth/me works
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        // Alice transactions across 2025 and 2026
        createTx(tokenA, "INCOME", "10000.00", "Salary", "2025-01-15");
        createTx(tokenA, "INCOME", "25000.50", "Salary", "2026-01-10");
        createTx(tokenA, "EXPENSE", "3000.25", "Food", "2026-01-12");
        createTx(tokenA, "EXPENSE", "2000.00", "Travel", "2026-02-05");

        // Bob transactions (completely separate)
        createTx(tokenB, "INCOME", "8000.00", "Freelance", "2026-02-01");

        // Alice all-time summary
        mockMvc.perform(get("/api/dashboard/summary").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(35000.50))
                .andExpect(jsonPath("$.totalExpense").value(5000.25))
                .andExpect(jsonPath("$.balance").value(30000.25))
                .andExpect(jsonPath("$.totalTransactions").value(4));

        // Alice date-range summary (2026 only)
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(25000.50))
                .andExpect(jsonPath("$.totalExpense").value(5000.25))
                .andExpect(jsonPath("$.totalTransactions").value(3));

        // Bob summary ignores spoofed userId query param and only sees Bob's 8000.00
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + tokenB)
                        .param("userId", "user-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(8000.00))
                .andExpect(jsonPath("$.totalExpense").value(0.00))
                .andExpect(jsonPath("$.totalTransactions").value(1));

        // Alice category breakdown sorted descending
        mockMvc.perform(get("/api/dashboard/categories")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("type", "EXPENSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Food"))
                .andExpect(jsonPath("$[0].totalAmount").value(3000.25))
                .andExpect(jsonPath("$[1].category").value("Travel"))
                .andExpect(jsonPath("$[1].totalAmount").value(2000.00));

        // Alice monthly breakdown separates 2025-01 and 2026-01 chronologically
        mockMvc.perform(get("/api/dashboard/monthly").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].month").value("2025-01"))
                .andExpect(jsonPath("$[0].totalIncome").value(10000.00))
                .andExpect(jsonPath("$[1].month").value("2026-01"))
                .andExpect(jsonPath("$[1].totalIncome").value(25000.50))
                .andExpect(jsonPath("$[1].totalExpense").value(3000.25))
                .andExpect(jsonPath("$[2].month").value("2026-02"))
                .andExpect(jsonPath("$[2].totalExpense").value(2000.00));

        // Regression: /api/transactions returns Alice's 4 items
        mockMvc.perform(get("/api/transactions").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
    }
}
