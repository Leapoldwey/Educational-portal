package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record AttachmentDto(UUID id,
                            String key,
                            String url,
                            @Size(max = 255, message = "filename must be 0-255 characters")
                            String filename,
                            @JsonProperty("mime_type")
                            String mimeType,
                            Long size) { }
