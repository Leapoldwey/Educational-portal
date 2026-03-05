package org.example.core.chat;

import java.util.List;
import java.util.UUID;

public record SentMessageEvent(UUID id,
                               UUID fromUserId,
                               UUID messageId,
                               String senderDisplayName,
                               List<UUID> participants) {
}
