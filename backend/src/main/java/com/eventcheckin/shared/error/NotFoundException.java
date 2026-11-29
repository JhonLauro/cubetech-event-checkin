package com.eventcheckin.shared.error;

/** Thrown when something the client asked for does not exist (or must not be revealed). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
