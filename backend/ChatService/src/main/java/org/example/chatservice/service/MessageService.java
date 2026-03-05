package org.example.chatservice.service;

import org.example.chatservice.dto.message.MessageDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.UUID;

public interface MessageService {
    MessageDto editMessage(UUID conversationId, UUID messageId, UUID editorId, String newContent);

    Page<MessageDto> findMessagesByConversationIdAndDate(UUID conversationId,
                                                         UUID userId,
                                                         Instant before,
                                                         Pageable pageable);

    MessageDto findMessageById(UUID messageId, UUID userId);

    Page<MessageDto> findMessageByText(UUID userId, UUID conversationId, String text, Pageable pageable);

    void deleteMessageForEveryone(UUID conversationId, UUID messageId, UUID userId);
}
