package com.calitrack.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Size(max = 254, message = "Email is too long")
        String email,

        @NotBlank(message = "Password is required")
        @Size(max = 200, message = "Password is too long")
        String password) {

    public LoginRequest {
        // Be forgiving about stray spaces (copy/paste, keyboards) before validation runs.
        if (email != null) {
            email = email.strip();
        }
    }
}
