package org.example.authservice.dto.token;

import java.time.LocalDateTime;
import java.util.UUID;

public record TokenCreationResult(UUID tokenId, String plain, LocalDateTime expiresAt) {
}
