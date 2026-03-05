package org.example.tutorservice.dto.attachment;

import java.time.Instant;

public record PresignedUpload(String key, String url, Instant expiresAt) {
}
