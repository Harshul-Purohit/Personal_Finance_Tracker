package com.personalfinance.tracker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.personalfinance.tracker.model.Transaction;
import com.personalfinance.tracker.model.TransactionType;
import com.personalfinance.tracker.model.User;
import com.personalfinance.tracker.repository.TransactionRepository;
import com.personalfinance.tracker.repository.UserRepository;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Verifies cross-user transaction ownership isolation and auth/health regression
 * across the full Spring Security filter chain using two authenticated test users.
 */
@SpringBootTest
class TransactionOwnershipSecurityTest {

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
                    .sorted(Comparator.comparing(Transaction::getDate).reversed()
                            .thenComparing(Transaction::getCreatedAt, Comparator.reverseOrder()))
                    .toList();
        });

        when(transactionRepository.findByIdAndUserId(any(), any())).thenAnswer(inv -> {
            String id = inv.getArgument(0);
            String userId = inv.getArgument(1);
            Transaction tx = txStore.get(id);
            if (tx != null && userId.equals(tx.getUserId())) {
                return Optional.of(tx);
            }
            return Optional.empty();
        });

        when(transactionRepository.deleteByIdAndUserId(any(), any())).thenAnswer(inv -> {
            String id = inv.getArgument(0);
            String userId = inv.getArgument(1);
            Transaction tx = txStore.get(id);
            if (tx != null && userId.equals(tx.getUserId())) {
                txStore.remove(id);
                return 1L;
            }
            return 0L;
        });

        when(transactionRepository.findByFilters(any(), any(), any(), any(), any(), any(Sort.class)))
                .thenAnswer(inv -> {
                    String userId = inv.getArgument(0);
                    TransactionType type = inv.getArgument(1);
                    String category = inv.getArgument(2);
                    LocalDate startDate = inv.getArgument(3);
                    LocalDate endDate = inv.getArgument(4);

                    return txStore.values().stream()
                            .filter(tx -> userId.equals(tx.getUserId()))
                            .filter(tx -> type == null || tx.getType() == type)
                            .filter(tx -> category == null || category.isBlank()
                                    || tx.getCategory().equalsIgnoreCase(category.trim()))
                            .filter(tx -> startDate == null || !tx.getDate().isBefore(startDate))
                            .filter(tx -> endDate == null || !tx.getDate().isAfter(endDate))
                            .toList();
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
        return json.get("token").asString();
    }

    @Test
    void enforcesStrictCrossUserIsolationAndPreservesAuthAndHealth() throws Exception {
        // Regression: health endpoint remains public
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        String tokenUserA = registerAndLogin("User A", "usera@example.com");
        String tokenUserB = registerAndLogin("User B", "userb@example.com");

        // Regression: /api/auth/me works for both users
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenUserA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("usera@example.com"));
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("userb@example.com"));

        // 1. User A creates a transaction
        MvcResult createResult = mockMvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + tokenUserA)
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
                .andReturn();

        String txId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asString();
        assertThat(txId).isNotBlank();

        // 2. User A can retrieve it
        mockMvc.perform(get("/api/transactions/" + txId)
                        .header("Authorization", "Bearer " + tokenUserA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Food"));

        // 3. User B cannot retrieve it
        mockMvc.perform(get("/api/transactions/" + txId)
                        .header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isNotFound());

        // 4. User B cannot update it
        mockMvc.perform(put("/api/transactions/" + txId)
                        .header("Authorization", "Bearer " + tokenUserB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "EXPENSE",
                                  "amount": 999.00,
                                  "category": "Tampered",
                                  "date": "2026-12-28"
                                }
                                """))
                .andExpect(status().isNotFound());

        // 5. User B cannot delete it
        mockMvc.perform(delete("/api/transactions/" + txId)
                        .header("Authorization", "Bearer " + tokenUserB))
                .andExpect(status().isNotFound());

        // 6. User B cannot access it through filters (and User A's record is still intact)
        mockMvc.perform(get("/api/transactions")
                        .header("Authorization", "Bearer " + tokenUserB)
                        .param("type", "EXPENSE")
                        .param("category", "Food"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/transactions/" + txId)
                        .header("Authorization", "Bearer " + tokenUserA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(450.00))
                .andExpect(jsonPath("$.category").value("Food"));
    }
}
