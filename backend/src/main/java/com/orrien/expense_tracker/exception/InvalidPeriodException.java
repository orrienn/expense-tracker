package com.orrien.expense_tracker.exception;

// The statistics period is reversed or too long (checked after the defaults are filled in)
public class InvalidPeriodException extends BadRequestException {

    public InvalidPeriodException(String message) {
        super(message);
    }
}
