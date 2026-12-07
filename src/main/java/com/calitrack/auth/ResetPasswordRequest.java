package com.calitrack.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Same password rules as {@link RegisterRequest}. */
public record ResetPasswordRequest(
        @NotBlank(message = "Email is required") String email,

        @NotBlank(message = "Code is required")
        @Pattern(regexp = "\\d{6}", message = "That code is not correct. Try again.") String code,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters")
        @Pattern(regexp = "(?s)^(?=.*\\p{L})(?=.*\\d).+$", message = "Password must contain a letter and a digit")
        String newPassword) {

    public ResetPasswordRequest {
        if (email != null) {
            email = email.strip();
        }
    }
}
