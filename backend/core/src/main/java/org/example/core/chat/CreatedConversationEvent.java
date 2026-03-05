package org.example.core.chat;

import java.util.List;
import java.util.UUID;

public record CreatedConversationEvent(UUID id,
                                       UUID fromUserId,
                                       UUID conversationId,
                                       String senderDisplayName,
                                       List<UUID> participants) {
}
