package org.example.chatservice.dto.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record MessageEditedEvent(@JsonProperty("conversation_id")
                                 UUID conversationId,
                                 @JsonProperty("message_id")
                                 UUID messageId,
                                 @JsonProperty("editor_id")
                                 UUID editorId,
                                 @JsonProperty("edited_at")
                                 Instant editedAt) {
}
