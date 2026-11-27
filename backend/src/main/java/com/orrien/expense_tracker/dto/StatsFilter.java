package com.orrien.expense_tracker.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Query parameters of GET /api/stats/summary, e.g. ?from=2025-12-01&to=2026-11-30. Both optional, both inclusive.
// No validation annotations here: the defaults depend on today's date, so StatsService fills them in
// first and only then checks the period (reversed or too long -> InvalidPeriodException, 400).
// A value that isn't a date (e.g. ?from=abc) is still rejected by Spring while binding (400).
public record StatsFilter(

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate from,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate to
) {
}
