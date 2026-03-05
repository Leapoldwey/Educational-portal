package org.example.materialservice.dto.attachment;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record AttachmentInitResponse(@JsonProperty("attachment_id")
                                     UUID attachmentId,
                                     @JsonProperty("upload_url")
                                     String uploadUrl,
                                     @JsonProperty("expires_at")
                                     String expiresAt,
                                     @JsonProperty("storage_key")
                                     String storageKey) {}

