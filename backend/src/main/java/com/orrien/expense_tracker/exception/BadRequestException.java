package com.orrien.expense_tracker.exception;

// Base class for "the request itself is invalid" when Bean Validation can't check it
// (e.g. the rule depends on today's date) -> 400 in GlobalExceptionHandler
public abstract class BadRequestException extends RuntimeException {

    protected BadRequestException(String message) {
        super(message);
    }
}
