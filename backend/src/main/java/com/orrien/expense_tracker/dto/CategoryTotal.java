package com.orrien.expense_tracker.dto;

import java.math.BigDecimal;

// Spending in one category over the period. category = null means "Uncategorized" (same as in ExpenseResponse).
public record CategoryTotal(CategoryResponse category, BigDecimal total, long count) {
}
