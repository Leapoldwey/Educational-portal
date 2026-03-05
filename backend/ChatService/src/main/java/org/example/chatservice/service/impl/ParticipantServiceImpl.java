package org.example.chatservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.chatservice.aop.Auditable;
import org.example.chatservice.dto.participant.ParticipantRemovedEvent;
import org.example.chatservice.dto.participant.ParticipantRoleChangedEvent;
import org.example.chatservice.dto.participant.ParticipantsAddedEvent;
import org.example.chatservice.dto.participant.AddParticipantRequest;
import org.example.chatservice.dto.participant.ParticipantDto;
import org.example.chatservice.entity.Conversation;
import org.example.chatservice.entity.ConversationParticipant;
import org.example.chatservice.enums.ConversationType;
import org.example.chatservice.enums.ParticipantRole;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.mapper.ConversationParticipantMapper;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.repository.ConversationRepository;
import org.example.chatservice.service.OutboxPublisher;
import org.example.chatservice.service.ParticipantService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ParticipantServiceImpl implements ParticipantService {
    private final OutboxPublisher outboxPublisher;
    private final ApplicationEventPublisher eventPublisher;
    private final ConversationRepository conversationRepository;
    private final ConversationParticipantMapper conversationParticipantMapper;
    private final ConversationParticipantRepository conversationParticipantRepository;

    @Override
    @Transactional
    @Auditable(action = "ADDED_PARTICIPANT", entityType = "Participant")
    public List<ParticipantDto> addParticipant(UUID conversationId,
                                               UUID userId,
                                               AddParticipantRequest addParticipantRequest) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_NOT_FOUND, conversationId));

        if (!conversationParticipantRepository
                .existsByConversationIdAndUserId(conversationId, userId)) {
            throw new BusinessException(ErrorCode.NOT_PARTICIPANT);
        }

        if (conversation.getType() == ConversationType.DIRECT) {
            throw new BusinessException(ErrorCode.INCORRECT_PARTICIPANT_TOTAL);
        }

        List<ConversationParticipant> participantEntities = addParticipantRequest.participants().entrySet().stream()
                .map(entry -> new ConversationParticipant(
                        UUID.randomUUID(),
                        conversation,
                        entry.getKey(),
                        ParticipantRole.MEMBER,
                        entry.getValue().displayName(),
                        entry.getValue().avatarUrl(),
                        null,
                        false,
                        Instant.now()
                ))
                .toList();

        conversationParticipantRepository.saveAll(participantEntities);

        eventPublisher.publishEvent(new ParticipantsAddedEvent(
                        conversationId,
                        userId,
                        participantEntities.stream()
                                .map(ConversationParticipant::getId)
                                .toList()
                )
        );

        outboxPublisher.addParticipantEvent(
                userId,
                conversationId,
                participantEntities.stream()
                        .filter(p -> p.getId().equals(userId))
                        .findFirst()
                        .map(ConversationParticipant::getDisplayName)
                        .orElse("Пользователь"),
                participantEntities.stream()
                        .map(ConversationParticipant::getUserId)
                        .toList()
        );

        return participantEntities.stream()
                .map(conversationParticipantMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    @Auditable(action = "CHANGE_PARTICIPANT_ROLE", entityType = "Participant")
    public void changeParticipantRole(UUID conversationId, UUID actorId, UUID targetUserId, ParticipantRole newRole) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_NOT_FOUND, conversationId));

        if (conversation.getType() != ConversationType.GROUP) {
            throw new BusinessException(ErrorCode.CHANT_CHANGE_ROLE_OUTSIDE_A_GROUP);
        }

        if (!conversationParticipantRepository.isAdmin(conversationId, actorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        ConversationParticipant target = conversationParticipantRepository
                .findActiveByConversationIdAndUserId(conversationId, targetUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_PARTICIPANT_NOT_FOUND));

        ParticipantRole oldRole = target.getRole();
        if (oldRole == newRole) {
            return;
        }

        if (oldRole == ParticipantRole.ADMIN) {
            long admins = conversationParticipantRepository.countAdmins(conversationId);
            if (admins <= 1) {
                throw new BusinessException(ErrorCode.CANNOT_CHANGE_LAST_ADMIN);
            }
        }

        target.setRole(newRole);
        conversationParticipantRepository.save(target);

        eventPublisher.publishEvent(new ParticipantRoleChangedEvent(
                conversationId,
                targetUserId,
                oldRole,
                newRole,
                actorId)
        );
    }

    @Override
    @Transactional
    @Auditable(action = "REMOVE_PARTICIPANT", entityType = "Participant")
    public void removeParticipant(UUID conversationId,
                                  UUID adminId,
                                  UUID targetUserId) {

        if (!conversationParticipantRepository.isAdmin(conversationId, adminId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        ConversationParticipant target = conversationParticipantRepository
                .findByConversationIdAndUserId(conversationId, targetUserId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.CONVERSATION_PARTICIPANT_NOT_FOUND, conversationId)
                );

        if (target.getRole() == ParticipantRole.ADMIN) {
            long admins = conversationParticipantRepository.countAdmins(conversationId);
            if (admins <= 1) {
                throw new BusinessException(ErrorCode.LAST_PARTICIPANT);
            }
        }

        target.setDeletedForUser(true);
        conversationParticipantRepository.save(target);

        eventPublisher.publishEvent(
                new ParticipantRemovedEvent(conversationId, targetUserId)
        );
    }
}
