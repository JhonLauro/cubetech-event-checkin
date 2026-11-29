package com.eventcheckin.features.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The registration form. Messages are shown next to each field as-is.
 * {@code waitlist = true} means "if the event is full, put me on the waitlist".
 */
public record RegisterRequest(

        @NotBlank(message = "Enter your full name.")
        @Size(max = 100, message = "Full name must be 100 characters or fewer.")
        String fullName,

        @NotBlank(message = "Enter your email address.")
        @Size(max = 254, message = "Email must be 254 characters or fewer.")
        // Stricter than the default @Email: needs a dot in the domain, e.g. name@example.com
        @Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Enter a valid email, like name@example.com.")
        String email,

        @NotBlank(message = "Enter your mobile number.")
        @Pattern(regexp = "^09\\d{9}$",
                message = "Enter an 11-digit mobile number starting with 09, like 09171234567.")
        String mobile,

        Boolean waitlist) {

    public RegisterRequest(String fullName, String email, String mobile) {
        this(fullName, email, mobile, false);
    }

    boolean joinWaitlist() {
        return Boolean.TRUE.equals(waitlist);
    }

    /** Trims spaces and lower-cases the email so duplicates are caught regardless of case. */
    RegisterRequest normalized() {
        return new RegisterRequest(fullName.trim().replaceAll("\\s+", " "),
                email.trim().toLowerCase(), mobile.trim(), joinWaitlist());
    }
}
