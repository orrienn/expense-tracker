package com.orrien.expense_tracker.controller;

import com.orrien.expense_tracker.dto.ExpenseFilter;
import com.orrien.expense_tracker.dto.ExpenseRequest;
import com.orrien.expense_tracker.dto.ExpenseResponse;
import com.orrien.expense_tracker.dto.PageResponse;
import com.orrien.expense_tracker.security.CurrentUserId;
import com.orrien.expense_tracker.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    // GET /api/expenses?from=2026-11-01&to=2026-11-30&categoryId=5&minAmount=10&sort=amount,desc&page=0&size=20
    // A record parameter without @RequestBody is filled from the URL query parameters (@ModelAttribute).
    // @Valid checks it; invalid or unparsable values -> 400 with an "errors" map, like for request bodies.
    @GetMapping
    public PageResponse<ExpenseResponse> list(@CurrentUserId Long userId, @Valid ExpenseFilter filter) {
        return expenseService.list(userId, filter);
    }

    // @Valid checks amount (positive, max 2 decimals) and date (required, not in the future)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@CurrentUserId Long userId, @Valid @RequestBody ExpenseRequest request) {
        return expenseService.create(userId, request);
    }

    @PutMapping("/{id}")
    public ExpenseResponse update(@CurrentUserId Long userId,
                                  @PathVariable Long id,
                                  @Valid @RequestBody ExpenseRequest request) {
        return expenseService.update(userId, id, request);
    }

    // 204 No Content: deleted successfully, nothing to return
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long userId, @PathVariable Long id) {
        expenseService.delete(userId, id);
    }
}
