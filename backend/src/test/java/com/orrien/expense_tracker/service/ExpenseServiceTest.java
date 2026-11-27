package com.orrien.expense_tracker.service;

import com.orrien.expense_tracker.dto.CategoryResponse;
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
import com.orrien.expense_tracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    private static final Long USER_ID = 1L;
    private static final LocalDate DATE = LocalDate.of(2026, 11, 1);

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ExpenseService expenseService;

    private final User owner = new User("jan@example.com", "hashed");

    @Test
    void list_returnsPageOfDtos() {
        Category food = categoryWithId(10L, "Food");
        List<Expense> content = List.of(expenseWithId(100L, "12.50", food), expenseWithId(101L, "3.00", null));
        // PageImpl = what the repository would return: 2 expenses on page 1 (of size 2) out of 5 in total
        when(expenseRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(content, PageRequest.of(1, 2), 5));

        PageResponse<ExpenseResponse> result = expenseService.list(USER_ID, filter(null, 1, 2));

        assertThat(result.content()).extracting(ExpenseResponse::id).containsExactly(100L, 101L);
        assertThat(result.content().get(0).category()).isEqualTo(new CategoryResponse(10L, "Food"));
        assertThat(result.content().get(1).category()).isNull();
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(5);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    void list_byDefault_requestsFirstPageNewestFirst() {
        Pageable pageable = listAndCapturePageable(ExpenseFilter.empty());

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(ExpenseFilter.DEFAULT_PAGE_SIZE);
        // id as a tie-breaker: same date -> the later-added expense first
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "date", "id"));
    }

    @Test
    void list_byDateAscending_sortsIdTheSameWay() {
        Pageable pageable = listAndCapturePageable(filter("date,asc", 0, 20));

        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "date", "id"));
    }

    @Test
    void list_byAmount_usesNewestFirstAsTieBreaker() {
        Pageable pageable = listAndCapturePageable(filter("amount,asc", 2, 50));

        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(50);
        assertThat(pageable.getSort()).isEqualTo(
                Sort.by(Sort.Direction.ASC, "amount").and(Sort.by(Sort.Direction.DESC, "date", "id")));
    }

    @Test
    void list_rejectsSortByFieldOutsideWhitelist() {
        // Normally stopped earlier by @Pattern in ExpenseFilter; the service must not sort by it either
        assertThatThrownBy(() -> expenseService.list(USER_ID, filter("user.passwordHash,asc", 0, 20)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(expenseRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void create_savesExpenseWithOwnCategory() {
        Category food = categoryWithId(10L, "Food");
        when(categoryRepository.findByIdAndUserId(10L, USER_ID)).thenReturn(Optional.of(food));
        when(userRepository.getReferenceById(USER_ID)).thenReturn(owner);
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseResponse result = expenseService.create(USER_ID, request("12.50", 10L));

        assertThat(result.amount()).isEqualByComparingTo("12.50");
        assertThat(result.category()).isEqualTo(new CategoryResponse(10L, "Food"));
        ArgumentCaptor<Expense> saved = ArgumentCaptor.forClass(Expense.class);
        verify(expenseRepository).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(owner);
        assertThat(saved.getValue().getCategory()).isSameAs(food);
    }

    @Test
    void create_withoutCategory_savesUncategorizedExpense() {
        when(userRepository.getReferenceById(USER_ID)).thenReturn(owner);
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseResponse result = expenseService.create(USER_ID, request("12.50", null));

        assertThat(result.category()).isNull();
        // No category id -> the category repository isn't even asked
        verify(categoryRepository, never()).findByIdAndUserId(any(), any());
    }

    @Test
    void create_throwsWhenCategoryIsMissingOrSomeoneElses() {
        when(categoryRepository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.create(USER_ID, request("12.50", 99L)))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void update_replacesAllFields() {
        Expense expense = expenseWithId(100L, "12.50", null);
        Category transport = categoryWithId(11L, "Transport");
        when(expenseRepository.findByIdAndUserId(100L, USER_ID)).thenReturn(Optional.of(expense));
        when(categoryRepository.findByIdAndUserId(11L, USER_ID)).thenReturn(Optional.of(transport));

        ExpenseRequest request = new ExpenseRequest(new BigDecimal("40.00"), "Taxi", DATE.minusDays(1), 11L);
        ExpenseResponse result = expenseService.update(USER_ID, 100L, request);

        assertThat(expense.getAmount()).isEqualByComparingTo("40.00");
        assertThat(expense.getDescription()).isEqualTo("Taxi");
        assertThat(expense.getDate()).isEqualTo(DATE.minusDays(1));
        assertThat(expense.getCategory()).isSameAs(transport);
        assertThat(result.category()).isEqualTo(new CategoryResponse(11L, "Transport"));
    }

    @Test
    void update_withoutCategory_detachesCategory() {
        Expense expense = expenseWithId(100L, "12.50", categoryWithId(10L, "Food"));
        when(expenseRepository.findByIdAndUserId(100L, USER_ID)).thenReturn(Optional.of(expense));

        ExpenseResponse result = expenseService.update(USER_ID, 100L, request("12.50", null));

        assertThat(expense.getCategory()).isNull();
        assertThat(result.category()).isNull();
    }

    @Test
    void update_throwsWhenNewCategoryIsSomeoneElses() {
        Category food = categoryWithId(10L, "Food");
        Expense expense = expenseWithId(100L, "12.50", food);
        when(expenseRepository.findByIdAndUserId(100L, USER_ID)).thenReturn(Optional.of(expense));
        when(categoryRepository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.update(USER_ID, 100L, request("99.00", 99L)))
                .isInstanceOf(CategoryNotFoundException.class);
        // Nothing was changed before the check failed
        assertThat(expense.getAmount()).isEqualByComparingTo("12.50");
        assertThat(expense.getCategory()).isSameAs(food);
    }

    @Test
    void update_throwsWhenExpenseIsMissingOrSomeoneElses() {
        when(expenseRepository.findByIdAndUserId(100L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.update(USER_ID, 100L, request("12.50", null)))
                .isInstanceOf(ExpenseNotFoundException.class);
    }

    @Test
    void delete_deletesOwnExpense() {
        Expense expense = expenseWithId(100L, "12.50", null);
        when(expenseRepository.findByIdAndUserId(100L, USER_ID)).thenReturn(Optional.of(expense));

        expenseService.delete(USER_ID, 100L);

        verify(expenseRepository).delete(expense);
    }

    @Test
    void delete_throwsWhenExpenseIsMissingOrSomeoneElses() {
        when(expenseRepository.findByIdAndUserId(100L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.delete(USER_ID, 100L))
                .isInstanceOf(ExpenseNotFoundException.class);
        verify(expenseRepository, never()).delete(any(Expense.class));
    }

    @SuppressWarnings("unchecked")
    private Pageable listAndCapturePageable(ExpenseFilter filter) {
        when(expenseRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());

        expenseService.list(USER_ID, filter);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(expenseRepository).findAll(any(Specification.class), pageable.capture());
        return pageable.getValue();
    }

    private static ExpenseFilter filter(String sort, int page, int size) {
        return new ExpenseFilter(null, null, null, null, null, null, sort, page, size);
    }

    private static ExpenseRequest request(String amount, Long categoryId) {
        return new ExpenseRequest(new BigDecimal(amount), "Lunch", DATE, categoryId);
    }

    // Entities have no setId() (the database assigns ids), so the test sets the field directly
    private Category categoryWithId(Long id, String name) {
        Category category = new Category(name, owner);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    private Expense expenseWithId(Long id, String amount, Category category) {
        Expense expense = new Expense(new BigDecimal(amount), "Lunch", DATE, category, owner);
        ReflectionTestUtils.setField(expense, "id", id);
        return expense;
    }
}
