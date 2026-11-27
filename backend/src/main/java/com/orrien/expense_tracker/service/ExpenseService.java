package com.orrien.expense_tracker.service;

import com.orrien.expense_tracker.dto.ExpenseFilter;
import com.orrien.expense_tracker.dto.ExpenseRequest;
import com.orrien.expense_tracker.dto.ExpenseResponse;
import com.orrien.expense_tracker.dto.PageResponse;
import com.orrien.expense_tracker.exception.CategoryNotFoundException;
import com.orrien.expense_tracker.exception.ExpenseNotFoundException;
import com.orrien.expense_tracker.model.Category;
import com.orrien.expense_tracker.model.Expense;
import com.orrien.expense_tracker.model.User;
import com.orrien.expense_tracker.repository.CategoryRepository;
import com.orrien.expense_tracker.repository.ExpenseRepository;
import com.orrien.expense_tracker.repository.ExpenseSpecifications;
import com.orrien.expense_tracker.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public ExpenseService(ExpenseRepository expenseRepository,
                          CategoryRepository categoryRepository,
                          UserRepository userRepository) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // The filter is already validated by @Valid in the controller (ranges, sort whitelist, page size).
    // Mapping to DTOs happens here, inside the transaction (see ExpenseResponse.from).
    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> list(Long userId, ExpenseFilter filter) {
        Pageable pageable = PageRequest.of(filter.page(), filter.size(), toSort(filter.sort()));
        Page<Expense> page = expenseRepository.findAll(toSpecification(userId, filter), pageable);
        return PageResponse.from(page.map(ExpenseResponse::from));
    }

    // Only the filters that were given end up in the WHERE clause; ownedBy() is always there
    private static Specification<Expense> toSpecification(Long userId, ExpenseFilter filter) {
        List<Specification<Expense>> conditions = new ArrayList<>();
        conditions.add(ExpenseSpecifications.ownedBy(userId));
        if (filter.from() != null) {
            conditions.add(ExpenseSpecifications.dateFrom(filter.from()));
        }
        if (filter.to() != null) {
            conditions.add(ExpenseSpecifications.dateTo(filter.to()));
        }
        if (filter.categoryId() != null) {
            conditions.add(ExpenseSpecifications.inCategory(filter.categoryId()));
        }
        if (filter.uncategorized()) {
            conditions.add(ExpenseSpecifications.uncategorized());
        }
        if (filter.minAmount() != null) {
            conditions.add(ExpenseSpecifications.amountAtLeast(filter.minAmount()));
        }
        if (filter.maxAmount() != null) {
            conditions.add(ExpenseSpecifications.amountAtMost(filter.maxAmount()));
        }
        return Specification.allOf(conditions);
    }

    // "amount,asc" -> ORDER BY amount ASC, date DESC, id DESC.
    // The extra columns make the order fully stable: with many equal amounts/dates the database could
    // otherwise return them in a different order for each page, so an expense could show up on two pages.
    private static Sort toSort(String sort) {
        String[] parts = sort.split(",");
        String property = parts[0];
        Sort.Direction direction = Sort.Direction.fromString(parts[1]);
        return switch (property) {
            case "date" -> Sort.by(direction, "date", "id");
            case "amount" -> Sort.by(direction, "amount").and(Sort.by(Sort.Direction.DESC, "date", "id"));
            // Can't happen after validation (@Pattern in ExpenseFilter), but never sort by an unknown field
            default -> throw new IllegalArgumentException("Unsupported sort property: " + property);
        };
    }

    @Transactional
    public ExpenseResponse create(Long userId, ExpenseRequest request) {
        Category category = resolveCategory(userId, request.categoryId());
        // Proxy with just the id, no SELECT needed (same as in CategoryService)
        User owner = userRepository.getReferenceById(userId);
        Expense saved = expenseRepository.save(new Expense(
                request.amount(), request.description(), request.date(), category, owner));
        return ExpenseResponse.from(saved);
    }

    @Transactional
    public ExpenseResponse update(Long userId, Long id, ExpenseRequest request) {
        Expense expense = findOwned(userId, id);
        Category category = resolveCategory(userId, request.categoryId());
        // PUT replaces all editable fields; categoryId = null makes the expense "Uncategorized".
        // No save() needed thanks to dirty checking (see CategoryService.update).
        expense.setAmount(request.amount());
        expense.setDescription(request.description());
        expense.setDate(request.date());
        expense.setCategory(category);
        return ExpenseResponse.from(expense);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        expenseRepository.delete(findOwned(userId, id));
    }

    private Expense findOwned(Long userId, Long id) {
        return expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ExpenseNotFoundException(id));
    }

    // The category id comes from the request body, so we must check it belongs to this user.
    // Otherwise anyone could attach an expense to someone else's category just by guessing its id.
    private Category resolveCategory(Long userId, Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
    }
}
