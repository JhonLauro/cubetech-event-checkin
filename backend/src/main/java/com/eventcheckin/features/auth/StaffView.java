package com.eventcheckin.features.auth;

/** The signed-in staff member as the frontend sees it (never includes the password hash). */
public record StaffView(Long id, String name, String username, StaffRole role) {

    public static StaffView of(StaffPrincipal principal) {
        return new StaffView(principal.id(), principal.name(), principal.username(), principal.role());
    }
}
