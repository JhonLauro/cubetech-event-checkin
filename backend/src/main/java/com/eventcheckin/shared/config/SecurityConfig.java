package com.eventcheckin.shared.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import com.eventcheckin.features.auth.StaffPrincipal;
import com.eventcheckin.features.auth.StaffView;
import com.eventcheckin.shared.error.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Who may call what, checked on the server for every request.
 *
 * <ul>
 *   <li>Attendee APIs are public.</li>
 *   <li>Everything under {@code /api/staff/**} needs a signed-in staff user. Signed-out calls get
 *       401 JSON, and the React app sends the browser to the sign-in page.</li>
 *   <li>Sign-in is a session cookie (HttpOnly). Passwords are checked against bcrypt hashes.</li>
 *   <li>CSRF uses the single-page-app pattern: an {@code XSRF-TOKEN} cookie that the app echoes
 *       back in the {@code X-XSRF-TOKEN} header on every POST/PUT/PATCH/DELETE.</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper json) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Organizer only: manage events, cancel registrations, promote from the waitlist.
                .requestMatchers(HttpMethod.POST, "/api/staff/events").hasRole("ORGANIZER")
                .requestMatchers(HttpMethod.PUT, "/api/staff/events/*").hasRole("ORGANIZER")
                .requestMatchers(HttpMethod.POST, "/api/staff/registrations/*/cancel",
                        "/api/staff/events/*/waitlist/promote").hasRole("ORGANIZER")
                // Any signed-in staff (Organizer or Door staff): check-in, undo, lists, export.
                .requestMatchers("/api/staff/**").authenticated()
                .anyRequest().permitAll())
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .formLogin(form -> form
                .loginProcessingUrl("/api/auth/login")
                .successHandler((request, response, authentication) -> {
                    loadCsrfToken(request); // the token is replaced on sign-in; send the new cookie now
                    writeJson(json, response, HttpStatus.OK,
                            StaffView.of((StaffPrincipal) authentication.getPrincipal()));
                })
                .failureHandler((request, response, exception) -> writeJson(json, response,
                        HttpStatus.UNAUTHORIZED, ApiError.of("BAD_CREDENTIALS", "Wrong username or password.")))
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, exception) -> writeJson(json, response,
                        HttpStatus.UNAUTHORIZED, ApiError.of("UNAUTHENTICATED", "Please sign in.")))
                .accessDeniedHandler((request, response, exception) -> writeJson(json, response,
                        HttpStatus.FORBIDDEN, ApiError.of("FORBIDDEN", "You do not have access to this."))))
            .httpBasic(basic -> basic.disable());
        return http.build();
    }

    private static void writeJson(ObjectMapper json, HttpServletResponse response, HttpStatus status,
                                  Object body) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), body);
    }

    private static void loadCsrfToken(HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (token != null) {
            token.getToken();
        }
    }

    /** Loads the CSRF token on every request so the XSRF-TOKEN cookie is always set. */
    static final class CsrfCookieFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                        FilterChain chain) throws ServletException, IOException {
            loadCsrfToken(request);
            chain.doFilter(request, response);
        }
    }
}
