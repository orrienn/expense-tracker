package com.orrien.expense_tracker.controller;

import com.orrien.expense_tracker.dto.StatsFilter;
import com.orrien.expense_tracker.dto.StatsSummaryResponse;
import com.orrien.expense_tracker.security.CurrentUserId;
import com.orrien.expense_tracker.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    // GET /api/stats/summary?from=2025-12-01&to=2026-11-30 (both optional, default: the last 12 months).
    // No @Valid: StatsFilter has no annotations to check, the period is validated in StatsService.
    @GetMapping("/summary")
    public StatsSummaryResponse summary(@CurrentUserId Long userId, StatsFilter filter) {
        return statsService.summary(userId, filter);
    }
}
