package org.example.core.auth;

import java.time.LocalDateTime;
import java.util.UUID;

public record PasswordChangedEvent(
        UUID id,
        UUID userId,
        String email,
        LocalDateTime updatedAt) {}
