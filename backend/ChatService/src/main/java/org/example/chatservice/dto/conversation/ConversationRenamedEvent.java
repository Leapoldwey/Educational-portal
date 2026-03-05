package org.example.chatservice.dto.conversation;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ConversationRenamedEvent(@JsonProperty("conversation_id")
                                       UUID conversationId,
                                       @JsonProperty("new_title")
                                       @Size(max = 255, message = "newTitle must be 0-255 characters")
                                       String newTitle,
                                       @JsonProperty("changed_by")
                                       UUID changedBy) { }
