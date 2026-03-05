package org.example.chatservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.chatservice.aop.Auditable;
import org.example.chatservice.dto.conversation.*;
import org.example.chatservice.dto.message.MessageDto;
import org.example.chatservice.dto.message.UnreadCountDto;
import org.example.chatservice.dto.participant.ParticipantSnapshot;
import org.example.chatservice.entity.Conversation;
import org.example.chatservice.entity.ConversationParticipant;
import org.example.chatservice.entity.Message;
import org.example.chatservice.enums.ConversationType;
import org.example.chatservice.enums.ParticipantRole;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.mapper.ConversationParticipantMapper;
import org.example.chatservice.metrics.DynamicCounters;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.repository.ConversationRepository;
import org.example.chatservice.repository.MessageRepository;
import org.example.chatservice.repository.MessageStatusRepository;
import org.example.chatservice.service.ConversationService;
import org.example.chatservice.service.OutboxPublisher;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {
    private final DynamicCounters counters;
    private final OutboxPublisher outboxPublisher;
    private final MessageRepository messageRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ConversationRepository conversationRepository;
    private final MessageStatusRepository messageStatusRepository;
    private final ConversationParticipantMapper conversationParticipantMapper;
    private final ConversationParticipantRepository conversationParticipantRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATED_CONVERSATION", entityType = "Conversation")
    public ConversationDto createConversation(UUID creatorId,
                                              Set<UUID> parts,
                                              ConversationType type,
                                              String title,
                                              Map<UUID, ParticipantSnapshot> snapshots) {
        Set<UUID> participants = new HashSet<>(parts);
        participants.add(creatorId);

        String directKey = null;
        if (type == ConversationType.DIRECT) {
            directKey = buildDirectKey(participants);

            Optional<Conversation> findExisting = conversationRepository.findByDirectKey(directKey);
            if (findExisting.isPresent()) {
                Conversation conv = findExisting.get();
                List<ConversationParticipant> existingParticipants = conversationParticipantRepository
                        .findByConversationId(conv.getId());

                return new ConversationDto(
                        conv.getId(),
                        conv.getType(),
                        conv.getTitle(),
                        existingParticipants.stream()
                                .map(conversationParticipantMapper::toDto)
                                .toList(),
                        null,
                        0,
                        conv.getCreatedAt(),
                        conv.getUpdatedAt(),
                        conv.getMetadata());
            }
        }

        Conversation conversation = new Conversation();
        conversation.setId(UUID.randomUUID());
        conversation.setType(type);
        conversation.setCreatedAt(Instant.now());

        if (type == ConversationType.DIRECT) {
            UUID otherId = participants.stream()
                    .filter(id -> !id.equals(creatorId))
                    .findFirst()
                    .orElse(null);
            String otherName = null;
            if (snapshots != null && otherId != null) {
                ParticipantSnapshot otherSnap = snapshots.get(otherId);
                if (otherSnap != null) {
                    otherName = otherSnap.displayName();
                }
            }
            conversation.setTitle(otherName != null ? otherName : title);
            conversation.setDirectKey(directKey);
        } else {
            conversation.setTitle(title);
        }

        try {
            conversationRepository.save(conversation);
        } catch (DataIntegrityViolationException ex) {
            if (type == ConversationType.DIRECT && directKey != null) {
                Optional<Conversation> maybe = conversationRepository.findByDirectKey(directKey);
                if (maybe.isPresent()) {
                    Conversation conv = maybe.get();
                    List<ConversationParticipant> existingParticipants =
                            conversationParticipantRepository.findByConversationId(conv.getId());
                    return new ConversationDto(
                            conv.getId(),
                            conv.getType(),
                            conv.getTitle(),
                            existingParticipants.stream().map(conversationParticipantMapper::toDto).toList(),
                            null,
                            0,
                            conv.getCreatedAt(),
                            conv.getUpdatedAt(),
                            conv.getMetadata()
                    );
                }
            }
            throw ex;
        }

        List<ConversationParticipant> participantEntities = participants.stream()
                .map(uid -> {
                    ParticipantSnapshot snapshot = snapshots != null ? snapshots.get(uid) : null;

                    String displayName = snapshot != null ? snapshot.displayName() : "User-" + uid.toString();
                    String avatarUrl = snapshot != null ? snapshot.avatarUrl() : null;

                    return new ConversationParticipant(
                            UUID.randomUUID(),
                            conversation,
                            uid,
                            uid.equals(creatorId) && type.equals(ConversationType.GROUP) ?
                                    ParticipantRole.ADMIN :
                                    ParticipantRole.MEMBER,
                            displayName,
                            avatarUrl,
                            null,
                            false,
                            Instant.now()
                    );
                })
                .collect(Collectors.toList());

        conversationParticipantRepository.saveAll(participantEntities);

        if (conversation.getType().equals(ConversationType.GROUP)) {
            String displayName = participantEntities.stream()
                    .filter(p -> p.getId().equals(creatorId))
                    .findFirst()
                    .map(ConversationParticipant::getDisplayName)
                    .orElse("Пользователь");

            outboxPublisher.createConversationEvent(
                    creatorId,
                    conversation.getId(),
                    displayName,
                    participantEntities.stream()
                            .map(ConversationParticipant::getUserId)
                            .toList()
            );
        }

        counters.counter(
                "chat.service.conversation.processed_total",
                Tags.of("entity", "conversation",
                        "operation", "created")
        ).increment();

        return new ConversationDto(
                conversation.getId(),
                conversation.getType(),
                conversation.getTitle(),
                participantEntities.stream()
                        .map(conversationParticipantMapper::toDto)
                        .toList(),
                null,
                0,
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                conversation.getMetadata()
        );
    }

    @Override
    @Transactional
    @Auditable(action = "RENAME_CONVERSATION", entityType = "Conversation")
    public RenamedConversationDto renameConversation(UUID conversationId, UUID actorId, String newTitle) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_NOT_FOUND, conversationId));

        if (conversation.getType() != ConversationType.GROUP &&
                !conversationParticipantRepository.isAdmin(conversationId, actorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        conversation.setTitle(newTitle);
        conversation.setUpdatedAt(Instant.now());

        conversationRepository.save(conversation);

        eventPublisher.publishEvent(new ConversationRenamedEvent(conversationId, newTitle, actorId));

        return new RenamedConversationDto(
                conversationId,
                actorId,
                newTitle
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConversationDtos> findAllConversationsByUserId(UUID userId, Pageable pageable) {
        Page<UUID> idsPage = conversationRepository.findIdsByParticipantUserId(userId, pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<Conversation> conversations = conversationRepository.findAllByIdsIn(idsPage.getContent());

        List<ConversationParticipant> participants = conversationParticipantRepository
                .findAllByConversationIdIn(idsPage.getContent());

        Map<UUID, List<ConversationParticipant>> participantsByConversation = participants.stream()
                .collect(Collectors.groupingBy(cp -> cp.getConversation().getId()));

        Map<UUID, Conversation> conversationMap = conversations.stream()
                .collect(Collectors.toMap(
                        Conversation::getId,
                        Function.identity(),
                        (existing, replacement) -> existing
                ));

        List<Message> lastMessages = messageRepository
                .findLastMessagesByConversationIds(idsPage.getContent());

        Map<UUID, Message> lastMessageMap = lastMessages.stream()
                .collect(Collectors.toMap(
                        message -> message.getConversation().getId(),
                        Function.identity()
                ));

        Map<UUID, Long> unreadCountMap = messageStatusRepository
                .countUnreadByConversationIds(idsPage.getContent(), userId)
                .stream()
                .collect(Collectors.toMap(
                        UnreadCountDto::conversationId,
                        UnreadCountDto::unreadCount
                ));

        List<ConversationDtos> dtos = idsPage.stream()
                .map(conversationMap::get)
                .filter(Objects::nonNull)
                .map(conversation -> mapToConversationDtos(
                        conversation,
                        userId,
                        participantsByConversation.getOrDefault(conversation.getId(), Collections.emptyList()),
                        lastMessageMap.get(conversation.getId()),
                        unreadCountMap.getOrDefault(conversation.getId(), 0L)
                ))
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    private ConversationDtos mapToConversationDtos(Conversation conversation,
                                                   UUID userId,
                                                   List<ConversationParticipant>participants,
                                                   Message lastMessage,
                                                   Long unreadCountLong) {

        MessageDto lastMessageDto = lastMessage != null ?
                new MessageDto(
                        lastMessage.getId(),
                        lastMessage.getConversation().getId(),
                        lastMessage.getFromUserId(),
                        lastMessage.getContent(),
                        List.of(),
                        lastMessage.getCreatedAt(),
                        lastMessage.isDeleted()
                ) : null;

        int unreadCount = unreadCountLong != null && unreadCountLong > Integer.MAX_VALUE ?
                Integer.MAX_VALUE : unreadCountLong != null ? unreadCountLong.intValue() : 0;

        Map<String, Object> metadata = conversation.getMetadata();

        String title = computeTitleForUser(conversation, userId, participants);

        return new ConversationDtos(
                conversation.getId(),
                conversation.getType(),
                title,
                lastMessageDto != null && lastMessageDto.content() != null ?
                        lastMessageDto.content() : "",
                unreadCount,
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                metadata
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ConversationDto findConversationById(UUID conversationId, UUID userId) {
        if (!conversationParticipantRepository
                .existsByConversationIdAndUserIdAndDeletedForUserFalse(conversationId, userId)) {
            throw new BusinessException(ErrorCode.NOT_PARTICIPANT);
        }

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_NOT_FOUND, conversationId));

        List<ConversationParticipant> participants = conversationParticipantRepository
                .findByConversationId(conversationId);

        Message lastMessage = messageRepository.findTopByConversationIdOrderByCreatedAtDesc(conversationId)
                .orElse(null);

        long unreadCount = messageStatusRepository.countUnread(conversationId, userId);

        String title = computeTitleForUser(conversation, userId, participants);

        return new ConversationDto(
                conversation.getId(),
                conversation.getType(),
                title,
                participants.stream()
                        .map(conversationParticipantMapper::toDto)
                        .toList(),
                lastMessage != null ? new MessageDto(
                        lastMessage.getId(),
                        lastMessage.getConversation().getId(),
                        lastMessage.getFromUserId(),
                        lastMessage.getContent(),
                        List.of(),
                        lastMessage.getCreatedAt(),
                        lastMessage.isDeleted()) :
                        null,
                (int) unreadCount,
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                conversation.getMetadata()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConversationDtos> findConversationByTitle(UUID userId, String title, Pageable pageable) {
        if (title.isEmpty() || title.length() > 255) {
            throw new BusinessException(ErrorCode.VALIDATION_EXCEPTION, "title", 1, 255);
        }

        Page<UUID> idsPage = conversationRepository.findIdsByTitleAndUserId(userId, title, pageable);

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<Conversation> conversations = conversationRepository.findAllByIdsIn(idsPage.getContent());

        List<ConversationParticipant> participants = conversationParticipantRepository
                .findAllByConversationIdIn(idsPage.getContent());

        Map<UUID, List<ConversationParticipant>> participantsByConversation = participants.stream()
                .collect(Collectors.groupingBy(cp -> cp.getConversation().getId()));

        Map<UUID, Conversation> conversationMap = conversations.stream()
                .collect(Collectors.toMap(
                        Conversation::getId,
                        Function.identity(),
                        (existing, replacement) -> existing
                ));

        List<Message> lastMessages = messageRepository
                .findLastMessagesByConversationIds(idsPage.getContent());

        Map<UUID, Message> lastMessageMap = lastMessages.stream()
                .collect(Collectors.toMap(
                        message -> message.getConversation().getId(),
                        Function.identity()
                ));

        Map<UUID, Long> unreadCountMap = messageStatusRepository
                .countUnreadByConversationIds(idsPage.getContent(), userId)
                .stream()
                .collect(Collectors.toMap(
                        UnreadCountDto::conversationId,
                        UnreadCountDto::unreadCount
                ));

        List<ConversationDtos> dtos = idsPage.stream()
                .map(conversationMap::get)
                .filter(Objects::nonNull)
                .map(conversation -> mapToConversationDtos(
                        conversation,
                        userId,
                        participantsByConversation.getOrDefault(conversation.getId(), Collections.emptyList()),
                        lastMessageMap.get(conversation.getId()),
                        unreadCountMap.getOrDefault(conversation.getId(), 0L)
                ))
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    @Auditable(action = "DELETED_CONVERSATION_FOR_USER", entityType = "Conversation")
    public void deleteConversationForUser(UUID conversationId, UUID userId) {
        ConversationParticipant cp = conversationParticipantRepository
                .findActiveByConversationIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_PARTICIPANT_NOT_FOUND));
        cp.setDeletedForUser(true);

        conversationParticipantRepository.save(cp);
    }

    @Override
    @Transactional
    public void deleteConversationForAll(UUID conversationId, UUID actorId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_NOT_FOUND, conversationId));

        if (    conversation.getType() != ConversationType.GROUP &&
                !conversationParticipantRepository.isAdmin(conversationId, actorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        conversationParticipantRepository.setDeletedForAllParticipants(conversationId, true);

        messageRepository.markMessagesDeletedByConversationId(conversationId);

        eventPublisher.publishEvent(new ConversationDeletedForAllEvent(conversationId, actorId));
    }

    private String buildDirectKey(Set<UUID> participants) {
        if (participants.size() != 2) {
            throw new BusinessException(ErrorCode.INCORRECT_PARTICIPANT_TOTAL);
        }
        List<UUID> sorted = participants.stream()
                .sorted()
                .toList();
        return sorted.get(0).toString() + "_" + sorted.get(1).toString();
    }

    private String computeTitleForUser(Conversation conversation, UUID userId, List<ConversationParticipant> participants) {
        if (conversation.getType() == ConversationType.GROUP) {
            return conversation.getTitle();
        }

        if (participants == null || participants.isEmpty()) {
            return conversation.getTitle();
        }

        for (ConversationParticipant p : participants) {
            if (!p.getUserId().equals(userId)) {
                if (p.getDisplayName() != null && !p.getDisplayName().isBlank()) {
                    return p.getDisplayName();
                }
                return p.getUserId().toString();
            }
        }

        return conversation.getTitle();
    }
}
