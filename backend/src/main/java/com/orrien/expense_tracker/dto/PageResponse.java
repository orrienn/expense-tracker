package com.orrien.expense_tracker.dto;

import org.springframework.data.domain.Page;

import java.util.List;

// One page of results plus what the frontend needs to draw the paging controls.
// Our own DTO instead of returning Spring's Page directly: Page has many extra fields
// (pageable, sort, first, last, empty...), and its JSON shape is not guaranteed to stay the same.
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
