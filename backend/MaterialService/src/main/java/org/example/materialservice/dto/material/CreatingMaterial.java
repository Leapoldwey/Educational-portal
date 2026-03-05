package org.example.materialservice.dto.material;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

public record CreatingMaterial(@Size(max = 512, message = "title must be 0-512 characters")
                               String title,
                               @Size(max = 4096, message = "description must be 0-4096 characters")
                               String description,
                               @JsonProperty("attachment_id")
                               UUID attachmentId,
                               @JsonProperty("content_type")
                               String contentType,
                               String visibility,
                               Map<String, Object> metadata,
                               boolean deleted) { }

