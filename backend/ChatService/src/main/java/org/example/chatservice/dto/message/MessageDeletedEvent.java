package org.example.chatservice.dto.message;

import java.util.UUID;

public record MessageDeletedEvent(UUID conversationId, UUID messageId) {
}
