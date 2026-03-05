package org.example.chatservice.dto.conversation;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.chatservice.enums.ConversationType;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ConversationDtos(UUID id,
                               ConversationType type,
                               String title,
                               @JsonProperty("last_message")
                               String lastMessage,
                               @JsonProperty("unread_count")
                               long unreadCount,
                               @JsonProperty("created_at")
                               Instant createdAt,
                               @JsonProperty("updated_adt")
                               Instant updatedAt,
                               Map<String, Object> metadata) { }
