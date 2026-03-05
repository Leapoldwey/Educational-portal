package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record TypingDto(@JsonProperty("conversation_id")
                        UUID conversationId,
                        @JsonProperty("user_id")
                        UUID userId,
                        boolean typing) { }
