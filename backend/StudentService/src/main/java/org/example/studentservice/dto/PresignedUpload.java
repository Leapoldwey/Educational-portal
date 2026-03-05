package org.example.studentservice.dto;

import java.time.Instant;

public record PresignedUpload(String key, String url, Instant expiresAt) {
}
