package com.calitrack.account;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Body of DELETE /api/account. The word must be sent, so a mis-wired call can never delete an account. */
public record DeleteAccountRequest(
        @NotNull(message = "Type DELETE to confirm")
        @Pattern(regexp = "DELETE", message = "Type DELETE to confirm")
        String confirmation) {
}
