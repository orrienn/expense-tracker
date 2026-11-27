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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    private static final Long USER_ID = 1L;
    private static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    // "Today" for every test, no matter when they run
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);

    @Mock
    private ExpenseRepository expenseRepository;

    private StatsService statsService;

    @BeforeEach
    void setUp() {
        // Built by hand (not @InjectMocks), because the Clock isn't a mock but a real fixed clock
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        statsService = new StatsService(expenseRepository, fixedClock);
    }

    @Test
    void withoutDates_usesLast12MonthsUpToToday() {
        StatsSummaryResponse result = statsService.summary(USER_ID, new StatsFilter(null, null));

        assertThat(result.from()).isEqualTo(LocalDate.of(2025, 12, 1));
        assertThat(result.to()).isEqualTo(TODAY);
        verify(expenseRepository).sumByCategory(USER_ID, LocalDate.of(2025, 12, 1), TODAY);
        verify(expenseRepository).sumByMonth(USER_ID, LocalDate.of(2025, 12, 1), TODAY);
        assertThat(result.byMonth()).hasSize(12);
        assertThat(result.byMonth().get(0).month()).isEqualTo(YearMonth.of(2025, 12));
        assertThat(result.byMonth().get(11).month()).isEqualTo(YearMonth.of(2026, 11));
    }

    @Test
    void withOnlyTo_defaultFromIs12MonthsBeforeIt() {
        StatsSummaryResponse result = statsService.summary(USER_ID, new StatsFilter(null, LocalDate.of(2026, 3, 15)));

        assertThat(result.from()).isEqualTo(LocalDate.of(2025, 4, 1));
        assertThat(result.to()).isEqualTo(LocalDate.of(2026, 3, 15));
    }

    @Test
    void withoutData_returnsZerosForEveryMonth() {
        StatsSummaryResponse result = statsService.summary(USER_ID, period("2026-01-10", "2026-03-05"));

        assertThat(result.total()).isEqualByComparingTo("0");
        assertThat(result.count()).isZero();
        assertThat(result.byCategory()).isEmpty();
        assertThat(result.byMonth())
                .containsExactly(empty(2026, 1), empty(2026, 2), empty(2026, 3));
    }

    @Test
    void fillsMissingMonths_acrossYearBoundary() {
        when(expenseRepository.sumByMonth(any(), any(), any())).thenReturn(List.of(
                new MonthTotalRow(2026, 1, new BigDecimal("20.00"), 2L),
                new MonthTotalRow(2025, 11, new BigDecimal("10.00"), 1L)));

        StatsSummaryResponse result = statsService.summary(USER_ID, period("2025-11-01", "2026-02-28"));

        // Oldest first, whatever order the database used; December and February had no expenses
        assertThat(result.byMonth()).containsExactly(
                new MonthTotal(YearMonth.of(2025, 11), new BigDecimal("10.00"), 1),
                empty(2025, 12),
                new MonthTotal(YearMonth.of(2026, 1), new BigDecimal("20.00"), 2),
                empty(2026, 2));
    }

    @Test
    void sumsCategories_andSortsLargestFirst() {
        when(expenseRepository.sumByCategory(any(), any(), any())).thenReturn(List.of(
                new CategoryTotalRow(null, null, new BigDecimal("30.00"), 3L),
                new CategoryTotalRow(1L, "Food", new BigDecimal("12.50"), 2L),
                new CategoryTotalRow(2L, "Transport", new BigDecimal("100.00"), 1L),
                new CategoryTotalRow(3L, "books", new BigDecimal("30.00"), 4L)));

        StatsSummaryResponse result = statsService.summary(USER_ID, period("2026-11-01", "2026-11-30"));

        assertThat(result.total()).isEqualByComparingTo("172.50");
        assertThat(result.count()).isEqualTo(10);
        // Equal totals (30.00): named category first (case-insensitive A-Z), "Uncategorized" (null) last
        assertThat(result.byCategory()).containsExactly(
                new CategoryTotal(new CategoryResponse(2L, "Transport"), new BigDecimal("100.00"), 1),
                new CategoryTotal(new CategoryResponse(3L, "books"), new BigDecimal("30.00"), 4),
                new CategoryTotal(null, new BigDecimal("30.00"), 3),
                new CategoryTotal(new CategoryResponse(1L, "Food"), new BigDecimal("12.50"), 2));
    }

    @Test
    void sameDayPeriod_isValid() {
        StatsSummaryResponse result = statsService.summary(USER_ID, period("2026-11-15", "2026-11-15"));

        assertThat(result.byMonth()).containsExactly(empty(2026, 11));
    }

    @Test
    void reversedPeriod_isRejected() {
        assertThatThrownBy(() -> statsService.summary(USER_ID, period("2026-11-02", "2026-11-01")))
                .isInstanceOf(InvalidPeriodException.class);
        verify(expenseRepository, never()).sumByCategory(any(), any(), any());
    }

    @Test
    void fromInTheFutureWithoutTo_isRejected() {
        // "to" defaults to today, which is before "from"
        assertThatThrownBy(() -> statsService.summary(USER_ID, new StatsFilter(LocalDate.of(2030, 1, 1), null)))
                .isInstanceOf(InvalidPeriodException.class);
    }

    @Test
    void periodOfExactly10Years_isValid_butOneDayMoreIsNot() {
        statsService.summary(USER_ID, period("2016-11-27", "2026-11-27"));

        assertThatThrownBy(() -> statsService.summary(USER_ID, period("2016-11-26", "2026-11-27")))
                .isInstanceOf(InvalidPeriodException.class)
                .hasMessage("The period can be at most 10 years");
        // Also when the long period comes from a missing "to" (= today)
        assertThatThrownBy(() -> statsService.summary(USER_ID, new StatsFilter(LocalDate.of(1, 1, 1), null)))
                .isInstanceOf(InvalidPeriodException.class);
    }

    private static StatsFilter period(String from, String to) {
        return new StatsFilter(LocalDate.parse(from), LocalDate.parse(to));
    }

    private static MonthTotal empty(int year, int month) {
        return new MonthTotal(YearMonth.of(year, month), BigDecimal.ZERO, 0);
    }
}
