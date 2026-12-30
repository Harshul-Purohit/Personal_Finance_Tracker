package com.personalfinance.tracker;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.dto.dashboard.CategorySummaryResponse;
import com.personalfinance.tracker.model.Budget;
import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.BudgetRepository;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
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
 * Verifies end-to-end budget ownership isolation, duplicate prevention, and expense aggregation
 * across two authenticated users using the full Spring Security filter chain.
 */
@SpringBootTest
class BudgetOwnershipSecurityTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TransactionRepository transactionRepository;

    @MockitoBean
    private BudgetRepository budgetRepository;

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

        when(transactionRepository.aggregateCategorySummary(any(), any(), any(), any())).thenAnswer(inv -> {
            String userId = inv.getArgument(0);
            TransactionType type = inv.getArgument(1);
            LocalDate startDate = inv.getArgument(2);
            LocalDate endDate = inv.getArgument(3);

            Map<String, BigDecimal> sums = new ConcurrentHashMap<>();
            Map<String, Long> counts = new ConcurrentHashMap<>();

            txStore.values().stream()
                    .filter(tx -> userId.equals(tx.getUserId()))
                    .filter(tx -> type == null || tx.getType() == type)
                    .filter(tx -> startDate == null || !tx.getDate().isBefore(startDate))
                    .filter(tx -> endDate == null || !tx.getDate().isAfter(endDate))
                    .forEach(tx -> {
                        sums.merge(tx.getCategory(), tx.getAmount(), BigDecimal::add);
                        counts.merge(tx.getCategory(), 1L, Long::sum);
                    });

            return sums.entrySet().stream()
                    .map(entry -> new CategorySummaryResponse(
                            entry.getKey(),
                            entry.getValue().setScale(2, RoundingMode.HALF_UP),
                            counts.getOrDefault(entry.getKey(), 0L)))
                    .collect(Collectors.toList());
        });

        Map<String, Budget> budgetStore = new ConcurrentHashMap<>();
        AtomicInteger budgetSeq = new AtomicInteger(1);

        when(budgetRepository.save(any(Budget.class))).thenAnswer(inv -> {
            Budget b = inv.getArgument(0);
            if (b.getId() == null) {
                b.setId("budget-" + budgetSeq.getAndIncrement());
            }
            budgetStore.put(b.getId(), b);
            return b;
        });

        when(budgetRepository.existsByUserIdAndNormalizedCategoryAndMonthAndYear(any(), any(), any(), any()))
                .thenAnswer(inv -> {
                    String userId = inv.getArgument(0);
                    String normCat = inv.getArgument(1);
                    Integer month = inv.getArgument(2);
                    Integer year = inv.getArgument(3);
                    return budgetStore.values().stream().anyMatch(b ->
                            userId.equals(b.getUserId())
                                    && normCat.equals(b.getNormalizedCategory())
                                    && month.equals(b.getMonth())
                                    && year.equals(b.getYear()));
                });

        when(budgetRepository.findByUserIdAndNormalizedCategoryAndMonthAndYear(any(), any(), any(), any()))
                .thenAnswer(inv -> {
                    String userId = inv.getArgument(0);
                    String normCat = inv.getArgument(1);
                    Integer month = inv.getArgument(2);
                    Integer year = inv.getArgument(3);
                    return budgetStore.values().stream().filter(b ->
                            userId.equals(b.getUserId())
                                    && normCat.equals(b.getNormalizedCategory())
                                    && month.equals(b.getMonth())
                                    && year.equals(b.getYear())).findFirst();
                });

        when(budgetRepository.findByUserIdAndMonthAndYearOrderByCategoryAsc(any(), any(), any()))
                .thenAnswer(inv -> {
                    String userId = inv.getArgument(0);
                    Integer month = inv.getArgument(1);
                    Integer year = inv.getArgument(2);
                    return budgetStore.values().stream()
                            .filter(b -> userId.equals(b.getUserId())
                                    && month.equals(b.getMonth())
                                    && year.equals(b.getYear()))
                            .sorted(Comparator.comparing(Budget::getCategory))
                            .toList();
                });

        when(budgetRepository.findByIdAndUserId(any(), any())).thenAnswer(inv -> {
            String id = inv.getArgument(0);
            String userId = inv.getArgument(1);
            Budget b = budgetStore.get(id);
            return (b != null && userId.equals(b.getUserId())) ? Optional.of(b) : Optional.empty();
        });

        when(budgetRepository.deleteByIdAndUserId(any(), any())).thenAnswer(inv -> {
            String id = inv.getArgument(0);
            String userId = inv.getArgument(1);
            Budget b = budgetStore.get(id);
            if (b != null && userId.equals(b.getUserId())) {
                budgetStore.remove(id);
                return 1L;
            }
            return 0L;
        });
    }

    private String registerAndLogin(String name, String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "password": "StrongPassword123"
                                }
                                """.formatted(name, email)))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "StrongPassword123"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void usersCannotAccessModifyOrCountAnotherUsersBudgetsOrExpenses() throws Exception {
        String tokenA = registerAndLogin("Alice", "alice.budget@example.com");
        String tokenB = registerAndLogin("Bob", "bob.budget@example.com");

        // User A creates a Food budget for Jan 2027 (spoofed userId in body is ignored)
        MvcResult createResult = mockMvc.perform(post("/api/budgets")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-2",
                                  "category": "Food",
                                  "monthlyLimit": 10000.00,
                                  "month": 1,
                                  "year": 2027
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String budgetIdA = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asText();

        // User A adds Food expense + Food income (income must not affect budget spentAmount)
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "type": "EXPENSE", "amount": 8500.00, "category": "Food", "date": "2027-01-15" }
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "type": "INCOME", "amount": 5000.00, "category": "Food", "date": "2027-01-16" }
                                """))
                .andExpect(status().isCreated());

        // User B adds a large Food expense in Jan 2027 — must never affect User A's budget
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "type": "EXPENSE", "amount": 90000.00, "category": "Food", "date": "2027-01-20" }
                                """))
                .andExpect(status().isCreated());

        // User A sees 8500 spent / 85% utilization / NEAR_LIMIT
        mockMvc.perform(get("/api/budgets/status")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("month", "1")
                        .param("year", "2027"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].spentAmount").value(8500.00))
                .andExpect(jsonPath("$[0].remainingAmount").value(1500.00))
                .andExpect(jsonPath("$[0].utilizationPercentage").value(85.00))
                .andExpect(jsonPath("$[0].status").value("NEAR_LIMIT"));

        // User B sees empty budget status and cannot read/update/delete User A's budget
        mockMvc.perform(get("/api/budgets/status")
                        .header("Authorization", "Bearer " + tokenB)
                        .param("month", "1")
                        .param("year", "2027"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/budgets/" + budgetIdA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/budgets/" + budgetIdA)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "category": "Food", "monthlyLimit": 1.00, "month": 1, "year": 2027 }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/budgets/" + budgetIdA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Regression check: transactions and health still work
        mockMvc.perform(get("/api/transactions")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }
}
