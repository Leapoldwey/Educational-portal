package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageDto(UUID id,
                         @JsonProperty("conversation_id")
                         UUID conversationId,
                         @JsonProperty("from_user_id")
                         UUID fromUserId,
                         String content,
                         List<AttachmentDto> attachments,
                         @JsonProperty("created_at")
                         Instant createdAt,
                         boolean deleted) { }
