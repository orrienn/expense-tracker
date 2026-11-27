package com.orrien.expense_tracker.repository;

import java.math.BigDecimal;

// One row of ExpenseRepository.sumByCategory. Created by the query itself ("SELECT new ..."),
// so the database sends only these few numbers, not whole Expense entities.
// categoryId and categoryName are null for expenses without a category.
public record CategoryTotalRow(Long categoryId, String categoryName, BigDecimal total, Long count) {
}
