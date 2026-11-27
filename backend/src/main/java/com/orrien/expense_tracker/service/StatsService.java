package com.orrien.expense_tracker.service;

import com.orrien.expense_tracker.dto.CategoryResponse;
import com.orrien.expense_tracker.dto.CategoryTotal;
import com.orrien.expense_tracker.dto.MonthTotal;
import com.orrien.expense_tracker.dto.StatsFilter;
import com.orrien.expense_tracker.dto.StatsSummaryResponse;
import com.orrien.expense_tracker.exception.InvalidPeriodException;
import com.orrien.expense_tracker.repository.CategoryTotalRow;
import com.orrien.expense_tracker.repository.ExpenseRepository;
import com.orrien.expense_tracker.repository.MonthTotalRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatsService {

    // Default period: the current month and the 11 before it
    static final int DEFAULT_MONTHS = 12;
    // byMonth has one entry per month, so an unlimited period (?from=0001-01-01) would mean ~24 000 entries
    static final int MAX_PERIOD_YEARS = 10;

    // Largest total first; equal totals by name (A-Z), "Uncategorized" (category = null) after named ones
    private static final Comparator<CategoryTotal> LARGEST_FIRST = Comparator
            .comparing(CategoryTotal::total, Comparator.reverseOrder())
            .thenComparing(CategoryTotal::category,
                    Comparator.nullsLast(Comparator.comparing(CategoryResponse::name, String.CASE_INSENSITIVE_ORDER)));

    private final ExpenseRepository expenseRepository;
    private final Clock clock;

    public StatsService(ExpenseRepository expenseRepository, Clock clock) {
        this.expenseRepository = expenseRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public StatsSummaryResponse summary(Long userId, StatsFilter filter) {
        LocalDate to = filter.to() != null ? filter.to() : LocalDate.now(clock);
        LocalDate from = filter.from() != null
                ? filter.from()
                : YearMonth.from(to).minusMonths(DEFAULT_MONTHS - 1).atDay(1);
        validatePeriod(from, to);

        List<CategoryTotal> byCategory = expenseRepository.sumByCategory(userId, from, to).stream()
                .map(StatsService::toCategoryTotal)
                .sorted(LARGEST_FIRST)
                .toList();

        // Every expense is in exactly one category group, so these add up to the whole period
        BigDecimal total = byCategory.stream().map(CategoryTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long count = byCategory.stream().mapToLong(CategoryTotal::count).sum();

        List<MonthTotal> byMonth = allMonths(from, to, expenseRepository.sumByMonth(userId, from, to));

        return new StatsSummaryResponse(from, to, total, count, byCategory, byMonth);
    }

    // Checked here and not with annotations on StatsFilter: a missing date is filled in from today's date first,
    // and e.g. ?from=2030-01-01 is only reversed after "to" became today
    private static void validatePeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new InvalidPeriodException("'from' must not be after 'to'");
        }
        if (from.plusYears(MAX_PERIOD_YEARS).isBefore(to)) {
            throw new InvalidPeriodException("The period can be at most " + MAX_PERIOD_YEARS + " years");
        }
    }

    private static CategoryTotal toCategoryTotal(CategoryTotalRow row) {
        CategoryResponse category = row.categoryId() == null
                ? null
                : new CategoryResponse(row.categoryId(), row.categoryName());
        return new CategoryTotal(category, row.total(), row.count());
    }

    // The database only returns months that have expenses. The bar chart should show a gap as a zero bar,
    // so we walk through every month of the period and use 0 where the database had nothing.
    private static List<MonthTotal> allMonths(LocalDate from, LocalDate to, List<MonthTotalRow> rows) {
        Map<YearMonth, MonthTotalRow> byMonth = rows.stream()
                .collect(Collectors.toMap(row -> YearMonth.of(row.year(), row.month()), Function.identity()));

        List<MonthTotal> result = new ArrayList<>();
        for (YearMonth month = YearMonth.from(from); !month.isAfter(YearMonth.from(to)); month = month.plusMonths(1)) {
            MonthTotalRow row = byMonth.get(month);
            result.add(row == null
                    ? new MonthTotal(month, BigDecimal.ZERO, 0)
                    : new MonthTotal(month, row.total(), row.count()));
        }
        return result;
    }
}
