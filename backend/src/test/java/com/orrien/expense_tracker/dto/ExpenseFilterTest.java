package com.orrien.expense_tracker.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

// Runs the same Bean Validation that @Valid triggers in the controller, without starting Spring
class ExpenseFilterTest {

    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV_30 = LocalDate.of(2026, 11, 30);

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void missingParameters_getDefaults() {
        ExpenseFilter filter = ExpenseFilter.empty();

        assertThat(filter.sort()).isEqualTo("date,desc");
        assertThat(filter.page()).isZero();
        assertThat(filter.size()).isEqualTo(20);
        assertThat(filter.uncategorized()).isFalse();
        assertThat(validator.validate(filter)).isEmpty();
    }

    @Test
    void allFiltersTogether_areValid() {
        ExpenseFilter filter = new ExpenseFilter(NOV_1, NOV_30, 5L, false,
                new BigDecimal("10"), new BigDecimal("100"), "amount,asc", 2, 100);

        assertThat(validator.validate(filter)).isEmpty();
    }

    @Test
    void sameStartAndEnd_isValid() {
        ExpenseFilter filter = new ExpenseFilter(NOV_1, NOV_1, null, null,
                BigDecimal.TEN, BigDecimal.TEN, null, null, null);

        assertThat(validator.validate(filter)).isEmpty();
    }

    @Test
    void fromAfterTo_isRejected() {
        ExpenseFilter filter = new ExpenseFilter(NOV_30, NOV_1, null, null, null, null, null, null, null);

        assertThat(invalidFields(filter)).containsExactly("dateRangeValid");
    }

    @Test
    void minAmountGreaterThanMax_isRejected() {
        ExpenseFilter filter = new ExpenseFilter(null, null, null, null,
                new BigDecimal("100"), new BigDecimal("10"), null, null, null);

        assertThat(invalidFields(filter)).containsExactly("amountRangeValid");
    }

    @Test
    void categoryIdTogetherWithUncategorized_isRejected() {
        ExpenseFilter filter = new ExpenseFilter(null, null, 5L, true, null, null, null, null, null);

        assertThat(invalidFields(filter)).containsExactly("categoryFilterValid");
    }

    @Test
    void sortOutsideWhitelist_isRejected() {
        for (String sort : new String[] {"user.passwordHash,asc", "description,asc", "date", "date,up", "DATE,DESC"}) {
            ExpenseFilter filter = new ExpenseFilter(null, null, null, null, null, null, sort, null, null);

            assertThat(invalidFields(filter)).as(sort).containsExactly("sort");
        }
    }

    @Test
    void negativeValues_andTooLargePage_areRejected() {
        ExpenseFilter filter = new ExpenseFilter(null, null, null, null,
                new BigDecimal("-1"), null, null, -1, 101);

        assertThat(invalidFields(filter)).containsExactlyInAnyOrder("minAmount", "page", "size");
    }

    private static Set<String> invalidFields(ExpenseFilter filter) {
        Set<ConstraintViolation<ExpenseFilter>> violations = validator.validate(filter);
        return violations.stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
