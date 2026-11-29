package com.eventcheckin.shared.error;

/**
 * A request that breaks a business rule (event full, duplicate email, ...).
 * Sent as HTTP 409 with a stable {@code code} the screen can react to.
 */
public class ConflictException extends RuntimeException {

    private final String code;

    public ConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
