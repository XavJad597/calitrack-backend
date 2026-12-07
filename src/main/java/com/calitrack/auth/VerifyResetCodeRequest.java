package com.calitrack.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyResetCodeRequest(
        @NotBlank(message = "Email is required") String email,
        @NotBlank(message = "Code is required")
        @Pattern(regexp = "\\d{6}", message = "That code is not correct. Try again.") String code) {

    public VerifyResetCodeRequest {
        if (email != null) {
            email = email.strip();
        }
    }
}
