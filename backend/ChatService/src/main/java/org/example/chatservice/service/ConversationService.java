package org.example.chatservice.service;

import org.example.chatservice.dto.conversation.ConversationDto;
import org.example.chatservice.dto.conversation.ConversationDtos;
import org.example.chatservice.dto.conversation.RenamedConversationDto;
import org.example.chatservice.dto.participant.ParticipantSnapshot;
import org.example.chatservice.enums.ConversationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface ConversationService {
    ConversationDto createConversation(UUID creatorId,
                                       Set<UUID> participants,
                                       ConversationType type,
                                       String title,
                                       Map<UUID, ParticipantSnapshot> snapshots);

    RenamedConversationDto renameConversation(UUID conversationId, UUID actorId, String newTitle);

    Page<ConversationDtos> findAllConversationsByUserId(UUID userId, Pageable pageable);

    ConversationDto findConversationById(UUID conversationId, UUID userId);

    Page<ConversationDtos> findConversationByTitle(UUID userId, String title, Pageable pageable);

    void deleteConversationForUser(UUID conversationId, UUID userId);

    void deleteConversationForAll(UUID conversationId, UUID actorId);
}
