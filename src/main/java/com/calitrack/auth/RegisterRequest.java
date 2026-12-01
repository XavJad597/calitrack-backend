package com.calitrack.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Password rules (shown as a checklist in the app): 8-72 characters, at least one letter and one
 * digit. 72 is BCrypt's limit; the service also checks the byte length (non-ASCII characters).
 */
public record RegisterRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 254, message = "Email is too long")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters")
        @Pattern(regexp = "(?s)^(?=.*\\p{L})(?=.*\\d).+$", message = "Password must contain a letter and a digit")
        String password) {

    public RegisterRequest {
        // Be forgiving about stray spaces (copy/paste, keyboards) before validation runs.
        if (email != null) {
            email = email.strip();
        }
    }
}
