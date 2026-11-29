package com.eventcheckin.shared.error;

import java.util.Map;

/**
 * The JSON body of every error response.
 *
 * @param code        stable machine-readable code, e.g. NOT_FOUND or VALIDATION_FAILED
 * @param message     friendly message the screen can show as-is
 * @param fieldErrors per-field messages for forms (empty when not a form error)
 */
public record ApiError(String code, String message, Map<String, String> fieldErrors) {

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, Map.of());
    }
}
