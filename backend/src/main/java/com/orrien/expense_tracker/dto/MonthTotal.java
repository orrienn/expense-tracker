package com.orrien.expense_tracker.dto;

import java.math.BigDecimal;
import java.time.YearMonth;

// Spending in one calendar month. YearMonth is sent as "2026-11".
// Months without expenses are included too, with total 0 and count 0.
public record MonthTotal(YearMonth month, BigDecimal total, long count) {
}
