package com.orrien.expense_tracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Response of GET /api/stats/summary: everything the dashboard needs in one request.
// from/to: the period actually used (after defaults), so the frontend can show it.
// byCategory: largest total first. byMonth: every month of the period, oldest first.
public record StatsSummaryResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal total,
        long count,
        List<CategoryTotal> byCategory,
        List<MonthTotal> byMonth
) {
}
