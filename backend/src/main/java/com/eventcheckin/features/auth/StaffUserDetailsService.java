package com.eventcheckin.features.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads staff accounts from the staff_users table for Spring Security's sign-in. */
@Service
public class StaffUserDetailsService implements UserDetailsService {

    private final StaffUserRepository staffUsers;

    public StaffUserDetailsService(StaffUserRepository staffUsers) {
        this.staffUsers = staffUsers;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return staffUsers.findByUsername(username.trim())
                .map(StaffPrincipal::of)
                .orElseThrow(() -> new UsernameNotFoundException("No staff user with that username."));
    }
}
