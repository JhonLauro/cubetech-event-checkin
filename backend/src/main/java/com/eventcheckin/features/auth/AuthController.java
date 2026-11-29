package com.eventcheckin.features.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eventcheckin.shared.error.ApiError;

/**
 * Who is signed in. Sign-in and sign-out themselves are handled by Spring Security
 * at POST /api/auth/login and POST /api/auth/logout (see SecurityConfig).
 */
@RestController
public class AuthController {

    @GetMapping("/api/auth/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal StaffPrincipal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiError.of("UNAUTHENTICATED", "Please sign in."));
        }
        return ResponseEntity.ok(StaffView.of(principal));
    }
}
