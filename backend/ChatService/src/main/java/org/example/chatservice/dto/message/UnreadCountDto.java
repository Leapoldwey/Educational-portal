package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record UnreadCountDto(@JsonProperty("conversation_id")
                             UUID conversationId,
                             @JsonProperty("unread_count")
                             Long unreadCount) {
}
