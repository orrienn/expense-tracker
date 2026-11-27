package com.orrien.expense_tracker.repository;

import java.math.BigDecimal;

// One row of ExpenseRepository.sumByMonth: only months that have at least one expense
public record MonthTotalRow(Integer year, Integer month, BigDecimal total, Long count) {
}
