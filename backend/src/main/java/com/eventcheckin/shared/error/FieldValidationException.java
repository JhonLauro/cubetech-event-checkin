package com.eventcheckin.shared.error;

/** A business-rule problem with one form field, shown next to that field (HTTP 400). */
public class FieldValidationException extends RuntimeException {

    private final String field;

    public FieldValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
