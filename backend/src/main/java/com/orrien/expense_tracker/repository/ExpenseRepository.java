package com.orrien.expense_tracker.repository;

import com.orrien.expense_tracker.model.Category;
import com.orrien.expense_tracker.model.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

// Like CategoryRepository: every read takes userId, so a user can never reach another user's expenses.
// For the filtered list the userId condition is part of the Specification (ExpenseSpecifications.ownedBy).
// JpaSpecificationExecutor adds findAll(Specification, ...): queries built from optional filters at runtime.
public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    // Overridden only to add @EntityGraph: it loads the categories in the same query (LEFT JOIN).
    // Without it, mapping each expense to ExpenseResponse would run one extra SELECT per expense
    // for its LAZY category ("N+1 problem"). With a Pageable, Spring runs two queries:
    // one for the page (LIMIT/OFFSET) and a COUNT for totalElements.
    @Override
    @EntityGraph(attributePaths = "category")
    Page<Expense> findAll(Specification<Expense> spec, Pageable pageable);

    // Someone else's expense looks exactly like a missing one (empty Optional)
    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    // Used before deleting a category: its expenses stay, but become "Uncategorized".
    // One UPDATE for all of them instead of loading and saving each expense.
    // @Modifying is required for UPDATE/DELETE queries; returns the number of changed rows.
    @Modifying
    @Query("UPDATE Expense e SET e.category = null WHERE e.category = :category")
    int clearCategory(@Param("category") Category category);
}
