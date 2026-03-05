package org.example.chatservice.dto.conversation;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record ConversationDeletedForAllEvent(@JsonProperty("conversation_id")
                                             UUID conversationId,
                                             @JsonProperty("actor_id")
                                             UUID actorId) {
}
