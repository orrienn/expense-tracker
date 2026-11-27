package com.orrien.expense_tracker.repository;

import com.orrien.expense_tracker.model.Expense;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;

// Building blocks for the expense list query. Each Specification is one condition of the WHERE clause;
// the service joins only the ones the user asked for with Specification.allOf(...) (= AND).
// The strings ("date", "amount"...) are field names of the Expense entity, not column names.
public final class ExpenseSpecifications {

    private ExpenseSpecifications() {
    }

    // Always added: a user only ever sees their own expenses
    public static Specification<Expense> ownedBy(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
    }

    public static Specification<Expense> dateFrom(LocalDate from) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("date"), from);
    }

    public static Specification<Expense> dateTo(LocalDate to) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("date"), to);
    }

    // Filtering by someone else's category id is harmless: ownedBy() is still applied, so it just finds nothing
    public static Specification<Expense> inCategory(Long categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Expense> uncategorized() {
        return (root, query, cb) -> cb.isNull(root.get("category"));
    }

    public static Specification<Expense> amountAtLeast(BigDecimal min) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("amount"), min);
    }

    public static Specification<Expense> amountAtMost(BigDecimal max) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("amount"), max);
    }
}
