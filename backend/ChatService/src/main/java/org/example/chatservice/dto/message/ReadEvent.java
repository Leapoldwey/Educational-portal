package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record ReadEvent(@JsonProperty("conversation_id")
                        UUID conversationId,
                        @JsonProperty("user_id")
                        UUID userId,
                        @JsonProperty("message_id")
                        UUID messageId) {
}
