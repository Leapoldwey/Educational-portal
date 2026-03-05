package org.example.core.auth;

import java.time.LocalDateTime;
import java.util.UUID;

public record TokenRequestedEvent(
        UUID eventId,
        UUID tokenId,
        UUID userId,
        String email,
        String action,
        String tokenType,
        LocalDateTime expiresAt,
        String encrypted,
        String keyId
) {}
