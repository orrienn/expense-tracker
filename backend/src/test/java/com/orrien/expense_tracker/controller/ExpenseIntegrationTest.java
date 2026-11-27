package com.orrien.expense_tracker.controller;

import com.jayway.jsonpath.JsonPath;
import com.orrien.expense_tracker.model.Category;
import com.orrien.expense_tracker.model.User;
import com.orrien.expense_tracker.repository.CategoryRepository;
import com.orrien.expense_tracker.repository.ExpenseRepository;
import com.orrien.expense_tracker.repository.UserRepository;
import com.orrien.expense_tracker.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Integration test on H2, like CategoryIntegrationTest: real HTTP flow, security and SQL
@SpringBootTest
@AutoConfigureMockMvc
class ExpenseIntegrationTest {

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
    private User bob;
    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        // The H2 database is shared by all integration tests, so every test uses fresh, unique emails
        alice = createUser();
        bob = createUser();
        aliceToken = jwtService.generateToken(alice).getTokenValue();
        bobToken = jwtService.generateToken(bob).getTokenValue();
    }

    @Test
    void expensesRequireToken() throws Exception {
        mockMvc.perform(get("/api/expenses"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAndList_returnsNewestFirstWithNestedCategory() throws Exception {
        Category food = categoryRepository.save(new Category("Food", alice));
        createExpense(aliceToken, expenseJson("10.00", "2026-01-15", null));
        createExpense(aliceToken, expenseJson("12.50", "2026-03-01", food.getId()));
        createExpense(aliceToken, expenseJson("7.99", "2026-02-10", null));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[0].date").value("2026-03-01"))
                .andExpect(jsonPath("$.content[0].amount").value(12.50))
                .andExpect(jsonPath("$.content[0].category.id").value(food.getId()))
                .andExpect(jsonPath("$.content[0].category.name").value("Food"))
                .andExpect(jsonPath("$.content[1].date").value("2026-02-10"))
                .andExpect(jsonPath("$.content[1].category").isEmpty())
                .andExpect(jsonPath("$.content[2].date").value("2026-01-15"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void userCannotSeeOrModifyAnotherUsersExpense() throws Exception {
        long expenseId = createExpense(aliceToken, expenseJson("12.50", "2026-03-01", null));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(bobToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(put("/api/expenses/" + expenseId).header("Authorization", bearer(bobToken))
                        .contentType(MediaType.APPLICATION_JSON).content(expenseJson("1.00", "2026-03-01", null)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/expenses/" + expenseId).header("Authorization", bearer(bobToken)))
                .andExpect(status().isNotFound());

        assertThat(expenseRepository.findById(expenseId).orElseThrow().getAmount()).isEqualByComparingTo("12.50");
    }

    @Test
    void userCannotUseAnotherUsersCategory() throws Exception {
        Category bobsCategory = categoryRepository.save(new Category("Bob's", bob));

        mockMvc.perform(post("/api/expenses").header("Authorization", bearer(aliceToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson("12.50", "2026-03-01", bobsCategory.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateAndDelete_ownExpense() throws Exception {
        Category food = categoryRepository.save(new Category("Food", alice));
        long expenseId = createExpense(aliceToken, expenseJson("12.50", "2026-03-01", food.getId()));

        // categoryId = null in PUT detaches the category
        mockMvc.perform(put("/api/expenses/" + expenseId).header("Authorization", bearer(aliceToken))
                        .contentType(MediaType.APPLICATION_JSON).content(expenseJson("20.00", "2026-03-02", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(20.00))
                .andExpect(jsonPath("$.date").value("2026-03-02"))
                .andExpect(jsonPath("$.category").isEmpty());

        mockMvc.perform(delete("/api/expenses/" + expenseId).header("Authorization", bearer(aliceToken)))
                .andExpect(status().isNoContent());
        assertThat(expenseRepository.existsById(expenseId)).isFalse();
    }

    // Each body breaks one rule from ExpenseRequest; all must be rejected before reaching the service
    static Stream<String> invalidBodies() {
        String tomorrow = LocalDate.now().plusDays(1).toString();
        return Stream.of(
                expenseJson("0", "2026-03-01", null),        // zero amount
                expenseJson("-5.00", "2026-03-01", null),    // negative amount
                expenseJson("1.999", "2026-03-01", null),    // more than 2 decimals
                expenseJson("12345678901", "2026-03-01", null), // more than 10 integer digits
                expenseJson("12.50", tomorrow, null),        // future date
                """
                {"amount": 12.50}
                """,                                          // missing date
                """
                {"date": "2026-03-01"}
                """                                           // missing amount
        );
    }

    @ParameterizedTest
    @MethodSource("invalidBodies")
    void invalidExpenseIsRejected(String body) throws Exception {
        mockMvc.perform(post("/api/expenses").header("Authorization", bearer(aliceToken))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filtersByDateRange_inclusive() throws Exception {
        createExpense(aliceToken, expenseJson("1.00", "2026-01-31", null));
        createExpense(aliceToken, expenseJson("2.00", "2026-02-01", null));
        createExpense(aliceToken, expenseJson("3.00", "2026-02-28", null));
        createExpense(aliceToken, expenseJson("4.00", "2026-03-01", null));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("from", "2026-02-01").param("to", "2026-02-28"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].date", contains("2026-02-28", "2026-02-01")));
    }

    @Test
    void filtersByCategory_andByUncategorized() throws Exception {
        Category food = categoryRepository.save(new Category("Food", alice));
        Category transport = categoryRepository.save(new Category("Transport", alice));
        createExpense(aliceToken, expenseJson("1.00", "2026-03-01", food.getId()));
        createExpense(aliceToken, expenseJson("2.00", "2026-03-02", transport.getId()));
        createExpense(aliceToken, expenseJson("3.00", "2026-03-03", null));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("categoryId", food.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].amount", contains(1.00)));
        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("uncategorized", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].amount", contains(3.00)));
    }

    @Test
    void filtersByAmountRange_inclusive() throws Exception {
        createExpense(aliceToken, expenseJson("9.99", "2026-03-01", null));
        createExpense(aliceToken, expenseJson("10.00", "2026-03-02", null));
        createExpense(aliceToken, expenseJson("50.00", "2026-03-03", null));
        createExpense(aliceToken, expenseJson("50.01", "2026-03-04", null));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("minAmount", "10").param("maxAmount", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].amount", contains(50.00, 10.00)));
    }

    @Test
    void combinesFilters() throws Exception {
        Category food = categoryRepository.save(new Category("Food", alice));
        createExpense(aliceToken, expenseJson("20.00", "2026-03-01", food.getId()));  // matches
        createExpense(aliceToken, expenseJson("5.00", "2026-03-02", food.getId()));   // amount too small
        createExpense(aliceToken, expenseJson("20.00", "2026-01-01", food.getId()));  // date too early
        createExpense(aliceToken, expenseJson("20.00", "2026-03-03", null));          // other category

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("from", "2026-02-01").param("categoryId", food.getId().toString())
                        .param("minAmount", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].date", contains("2026-03-01")));
    }

    @Test
    void filterByAnotherUsersCategory_findsNothing() throws Exception {
        Category bobsCategory = categoryRepository.save(new Category("Bob's", bob));
        createExpense(bobToken, expenseJson("12.50", "2026-03-01", bobsCategory.getId()));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("categoryId", bobsCategory.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void sortsByAmount_withNewestFirstForEqualAmounts() throws Exception {
        createExpense(aliceToken, expenseJson("30.00", "2026-03-01", null));
        createExpense(aliceToken, expenseJson("10.00", "2026-03-02", null));
        createExpense(aliceToken, expenseJson("10.00", "2026-03-03", null));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("sort", "amount,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].date", contains("2026-03-03", "2026-03-02", "2026-03-01")));
        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("sort", "amount,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].amount", contains(30.00, 10.00, 10.00)));
    }

    @Test
    void sortsByDateAscending() throws Exception {
        createExpense(aliceToken, expenseJson("1.00", "2026-03-02", null));
        createExpense(aliceToken, expenseJson("2.00", "2026-03-01", null));

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("sort", "date,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].date", contains("2026-03-01", "2026-03-02")));
    }

    @Test
    void pagesThroughResults() throws Exception {
        for (int day = 1; day <= 5; day++) {
            createExpense(aliceToken, expenseJson("1.00", "2026-03-0" + day, null));
        }

        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].date", contains("2026-03-03", "2026-03-02")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
        // The last page is not full
        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("page", "2").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].date", contains("2026-03-01")));
        // A page past the end is just empty, not an error
        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("page", "10").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(5));
    }

    // Each case: query parameter name, its value, and the key expected in the "errors" map
    static Stream<Arguments> invalidFilters() {
        return Stream.of(
                Arguments.of("sort", "user.passwordHash,asc", "sort"),
                Arguments.of("sort", "amount", "sort"),
                Arguments.of("page", "-1", "page"),
                Arguments.of("size", "0", "size"),
                Arguments.of("size", "101", "size"),
                Arguments.of("minAmount", "-5", "minAmount"),
                Arguments.of("from", "abc", "from"),          // not a date
                Arguments.of("from", "01.03.2026", "from"),   // not ISO format
                Arguments.of("categoryId", "food", "categoryId")
        );
    }

    @ParameterizedTest
    @MethodSource("invalidFilters")
    void invalidFilterIsRejected(String param, String value, String errorKey) throws Exception {
        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken)).param(param, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + errorKey).exists());
    }

    @Test
    void unparsableFilterValue_hasGenericMessage() throws Exception {
        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken)).param("from", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.from").value("invalid value"));
    }

    @Test
    void invalidRanges_areRejected() throws Exception {
        mockMvc.perform(get("/api/expenses").header("Authorization", bearer(aliceToken))
                        .param("from", "2026-03-02").param("to", "2026-03-01")
                        .param("minAmount", "50").param("maxAmount", "10")
                        .param("categoryId", "1").param("uncategorized", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dateRangeValid").exists())
                .andExpect(jsonPath("$.errors.amountRangeValid").exists())
                .andExpect(jsonPath("$.errors.categoryFilterValid").exists());
    }

    private User createUser() {
        return userRepository.save(new User(UUID.randomUUID() + "@example.com", "hashed"));
    }

    private long createExpense(String token, String body) throws Exception {
        String response = mockMvc.perform(post("/api/expenses").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String expenseJson(String amount, String date, Long categoryId) {
        return """
                {"amount": %s, "description": "Lunch", "date": "%s", "categoryId": %s}
                """.formatted(amount, date, categoryId);
    }
}
