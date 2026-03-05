package org.example.materialservice.dto.material;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record UpdatedMaterial(UUID id,
                              @JsonProperty("tutor_id")
                              UUID tutorId,
                              String title,
                              String description,
                              @JsonProperty("s3_key")
                              String s3Key,
                              @JsonProperty("content_type")
                              String contentType,
                              @JsonProperty("size_bytes")
                              Long sizeBytes,
                              String visibility,
                              Map<String, Object> metadata,
                              @JsonProperty("created_at")
                              Instant createdAt,
                              @JsonProperty("updated_at")
                              Instant updatedAt,
                              boolean deleted,
                              @JsonProperty("deleted_at")
                              Instant deletedAt) { }
