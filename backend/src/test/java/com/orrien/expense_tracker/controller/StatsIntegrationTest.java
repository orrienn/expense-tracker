package com.orrien.expense_tracker.controller;

import com.orrien.expense_tracker.model.Category;
import com.orrien.expense_tracker.model.Expense;
import com.orrien.expense_tracker.model.User;
import com.orrien.expense_tracker.repository.CategoryRepository;
import com.orrien.expense_tracker.repository.ExpenseRepository;
import com.orrien.expense_tracker.repository.UserRepository;
import com.orrien.expense_tracker.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Real SQL on H2: the GROUP BY queries, the LEFT JOIN for uncategorized expenses, and user isolation
@SpringBootTest
@AutoConfigureMockMvc
class StatsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    private User alice;
    private String aliceToken;

    @BeforeEach
    void setUp() {
        // Shared H2 database, so every test gets fresh users with unique emails
        alice = createUser();
        aliceToken = jwtService.generateToken(alice).getTokenValue();
    }

    @Test
    void summaryRequiresToken() throws Exception {
        mockMvc.perform(get("/api/stats/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void summarizesPeriodByCategoryAndMonth() throws Exception {
        Category food = categoryRepository.save(new Category("Food", alice));
        Category transport = categoryRepository.save(new Category("Transport", alice));
        saveExpense(alice, "10.00", "2026-01-01", food);       // first day of the period: included
        saveExpense(alice, "5.50", "2026-01-20", food);
        saveExpense(alice, "40.00", "2026-03-10", transport);
        saveExpense(alice, "3.25", "2026-03-31", null);        // last day of the period: included
        saveExpense(alice, "999.00", "2025-12-31", food);      // day before the period
        saveExpense(alice, "999.00", "2026-04-01", food);      // day after the period

        mockMvc.perform(get("/api/stats/summary").header("Authorization", bearer(aliceToken))
                        .param("from", "2026-01-01").param("to", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-01-01"))
                .andExpect(jsonPath("$.to").value("2026-03-31"))
                .andExpect(jsonPath("$.total").value(58.75))
                .andExpect(jsonPath("$.count").value(4))
                // Largest first; the uncategorized group has category = null
                .andExpect(jsonPath("$.byCategory[*].total", contains(40.00, 15.50, 3.25)))
                .andExpect(jsonPath("$.byCategory[0].category.name").value("Transport"))
                .andExpect(jsonPath("$.byCategory[1].category.id").value(food.getId()))
                .andExpect(jsonPath("$.byCategory[1].count").value(2))
                .andExpect(jsonPath("$.byCategory[2].category").isEmpty())
                // Every month, February without expenses included; YearMonth as "2026-01"
                .andExpect(jsonPath("$.byMonth[*].month", contains("2026-01", "2026-02", "2026-03")))
                .andExpect(jsonPath("$.byMonth[*].total", contains(15.50, 0, 43.25)))
                .andExpect(jsonPath("$.byMonth[*].count", contains(2, 0, 2)));
    }

    @Test
    void doesNotCountAnotherUsersExpenses() throws Exception {
        User bob = createUser();
        saveExpense(alice, "10.00", "2026-01-15", null);
        saveExpense(bob, "500.00", "2026-01-15", categoryRepository.save(new Category("Bob's", bob)));

        mockMvc.perform(get("/api/stats/summary").header("Authorization", bearer(aliceToken))
                        .param("from", "2026-01-01").param("to", "2026-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(10.00))
                .andExpect(jsonPath("$.byCategory", hasSize(1)))
                .andExpect(jsonPath("$.byCategory[0].category").isEmpty());
    }

    @Test
    void withoutDates_returnsLast12Months() throws Exception {
        saveExpense(alice, "7.00", LocalDate.now().toString(), null);

        mockMvc.perform(get("/api/stats/summary").header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.to").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.byMonth", hasSize(12)))
                .andExpect(jsonPath("$.byMonth[11].total").value(7.00))
                .andExpect(jsonPath("$.total").value(7.00));
    }

    @Test
    void invalidPeriod_isRejected() throws Exception {
        mockMvc.perform(get("/api/stats/summary").header("Authorization", bearer(aliceToken))
                        .param("from", "2026-03-01").param("to", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("'from' must not be after 'to'"));
        mockMvc.perform(get("/api/stats/summary").header("Authorization", bearer(aliceToken))
                        .param("from", "1990-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The period can be at most 10 years"));
    }

    @Test
    void unparsableDate_isRejected() throws Exception {
        mockMvc.perform(get("/api/stats/summary").header("Authorization", bearer(aliceToken))
                        .param("from", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.from").value("invalid value"));
    }

    private User createUser() {
        return userRepository.save(new User(UUID.randomUUID() + "@example.com", "hashed"));
    }

    private void saveExpense(User owner, String amount, String date, Category category) {
        expenseRepository.save(new Expense(new BigDecimal(amount), null, LocalDate.parse(date), category, owner));
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
