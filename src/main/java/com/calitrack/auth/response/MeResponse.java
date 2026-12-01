package com.calitrack.auth.response;

import java.util.UUID;

public record MeResponse(UUID id, String email) {
}
