package com.eventcheckin.features.auth;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * The signed-in staff member, kept in the HTTP session.
 * Carries the database id so actions like check-in can record who did them.
 */
public record StaffPrincipal(Long id, String name, String username, String passwordHash, StaffRole role)
        implements UserDetails {

    static StaffPrincipal of(StaffUser user) {
        return new StaffPrincipal(user.getId(), user.getName(), user.getUsername(),
                user.getPasswordHash(), user.getRole());
    }

    /** Spring roles: ROLE_ORGANIZER or ROLE_DOOR_STAFF. */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }
}
