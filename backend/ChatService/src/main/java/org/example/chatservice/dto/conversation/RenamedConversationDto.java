package org.example.chatservice.dto.conversation;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RenamedConversationDto(@JsonProperty("conversation_id")
                                     UUID conversationId,
                                     @JsonProperty("changed_by")
                                     UUID changedBy,
                                     @Size(max = 255, message = "conversation name must be 0-255 characters")
                                     @JsonProperty("new_conversation_name")
                                     String newConversationName) {
}
