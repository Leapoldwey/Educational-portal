package org.example.materialservice.dto.attachment;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record AttachmentCompleteResponse(@JsonProperty("attachment_id")
                                         UUID attachmentId,
                                         @JsonProperty("storage_key")
                                         String storageKey) {}
