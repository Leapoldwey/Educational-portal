package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChatMessageDto(UUID id,
                             @JsonProperty("conversation_id")
                             UUID conversationId,
                             String content,
                             @JsonProperty("temp_id")
                             String tempId,
                             @JsonProperty("from_user_id")
                             UUID fromUserId,
                             @JsonProperty("created_at")
                             Instant createdAt,
                             List<AttachmentDto> attachments) { }