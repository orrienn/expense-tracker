package com.orrien.expense_tracker.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

// Query parameters of GET /api/expenses, e.g. ?from=2026-11-01&categoryId=5&sort=amount,asc&page=1
// Spring creates this record from the URL parameters (names must match the record components).
// Every filter is optional: null = "don't filter by this".
public record ExpenseFilter(

        // Both date ends are inclusive. Without @DateTimeFormat Spring would expect a locale-specific
        // format (e.g. "11/27/26"); ISO.DATE means "2026-11-27", same as in JSON.
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate from,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate to,

        Long categoryId,

        // true = only expenses without a category; can't be combined with categoryId
        Boolean uncategorized,

        // Both amount ends are inclusive
        @PositiveOrZero
        BigDecimal minAmount,

        @PositiveOrZero
        BigDecimal maxAmount,

        // "field,direction". Only fields from this whitelist can be used for sorting:
        // sorting by any property (e.g. "user.passwordHash") could leak data through the order of results.
        @Pattern(regexp = "(date|amount),(asc|desc)", message = "must be one of: date or amount, followed by ,asc or ,desc")
        String sort,

        // Page number, counted from 0 (Spring Data convention)
        @Min(0)
        Integer page,

        // Capped, so nobody can ask for a million rows at once
        @Min(1)
        @Max(MAX_PAGE_SIZE)
        Integer size
) {
    public static final String DEFAULT_SORT = "date,desc";
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    // Defaults for missing parameters (runs before validation, like in RegisterRequest)
    public ExpenseFilter {
        if (sort == null || sort.isBlank()) {
            sort = DEFAULT_SORT;
        }
        if (page == null) {
            page = 0;
        }
        if (size == null) {
            size = DEFAULT_PAGE_SIZE;
        }
        if (uncategorized == null) {
            uncategorized = false;
        }
    }

    // No filters, first page, default sort
    public static ExpenseFilter empty() {
        return new ExpenseFilter(null, null, null, null, null, null, null, null, null);
    }

    @AssertTrue(message = "'from' must not be after 'to'")
    boolean isDateRangeValid() {
        return from == null || to == null || !from.isAfter(to);
    }

    @AssertTrue(message = "'minAmount' must not be greater than 'maxAmount'")
    boolean isAmountRangeValid() {
        return minAmount == null || maxAmount == null || minAmount.compareTo(maxAmount) <= 0;
    }

    @AssertTrue(message = "use either 'categoryId' or 'uncategorized', not both")
    boolean isCategoryFilterValid() {
        return categoryId == null || !uncategorized;
    }
}
