package org.example.chatservice.dto.attachment;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record AttachmentCompleteRequest(@JsonProperty("attachment_id")
                                        UUID attachmentId,
                                        Long size) {}
