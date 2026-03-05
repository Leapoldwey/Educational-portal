package org.example.chatservice.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chatservice.aop.Auditable;
import org.example.chatservice.dto.message.AttachmentDto;
import org.example.chatservice.dto.message.MessageDeletedEvent;
import org.example.chatservice.dto.message.MessageDto;
import org.example.chatservice.dto.message.MessageEditedEvent;
import org.example.chatservice.entity.Attachment;
import org.example.chatservice.entity.Message;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.repository.AttachmentRepository;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.repository.MessageRepository;
import org.example.chatservice.service.MessageService;
import org.example.chatservice.service.S3Service;
import org.example.chatservice.service.S3StorageService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {
    private final S3Service s3Service;
    private final S3StorageService s3StorageService;
    private final MessageRepository messageRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AttachmentRepository attachmentRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;

    @Override
    @Transactional
    @Auditable(action = "EDITED_MESSAGE", entityType = "Message")
    public MessageDto editMessage(UUID conversationId, UUID messageId, UUID editorId, String newContent) {
        if (!conversationParticipantRepository
                .existsByConversationIdAndUserId(conversationId, editorId)) {
            throw new BusinessException(ErrorCode.NOT_PARTICIPANT);
        }

        Message message = messageRepository.findByIdWithConversation(messageId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND, messageId));

        if (message.isDeleted()) {
            throw new BusinessException(ErrorCode.MESSAGE_WAS_DELETED);
        }

        if (!message.getConversation().getId().equals(conversationId)) {
            throw new BusinessException(ErrorCode.MESSAGE_IN_ANOTHER_CHAT);
        }

        if (!message.getFromUserId().equals(editorId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        message.setContent(newContent);
        message.setEditedAt(Instant.now());
        messageRepository.save(message);

        eventPublisher.publishEvent(
                new MessageEditedEvent(
                        message.getId(),
                        message.getConversation().getId(),
                        editorId,
                        message.getEditedAt()
                )
        );

        List<Attachment> attachments = attachmentRepository.findAllById(message.getAttachments());

        return toDto(message, attachments);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MessageDto> findMessagesByConversationIdAndDate(UUID conversationId,
                                                                UUID userId,
                                                                Instant before,
                                                                Pageable pageable) {
        if (!conversationParticipantRepository
                .existsByConversationIdAndUserId(conversationId, userId)) {
            throw new BusinessException(ErrorCode.NOT_PARTICIPANT);
        }

        Page<UUID> idsPage;

        if (before == null) {
            idsPage = messageRepository.findLatestIdsByConversation(conversationId, pageable);
        } else {
            idsPage = messageRepository.findBeforeIdsByConversation(conversationId, before, pageable);
        }

        if (idsPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idsPage.getTotalElements());
        }

        List<Message> messages = messageRepository.findAllByIdInWithConversation(idsPage.getContent());

        Map<UUID, Message> messageMap = messages.stream()
                .collect(Collectors.toMap(
                        Message::getId,
                        Function.identity()));

        Set<UUID> allAttIds = messages.stream()
                .flatMap(m -> m.getAttachments() == null ? Stream.empty() : m.getAttachments().stream())
                .collect(Collectors.toSet());

        List<Attachment> attachments = attachmentRepository.findAllById(allAttIds);

        Map<UUID, Attachment> attMap = attachments.stream()
                .collect(Collectors.toMap(
                        Attachment::getId,
                        Function.identity())
                );

        List<MessageDto> dtos = idsPage.getContent().stream()
                .map(messageMap::get)
                .filter(Objects::nonNull)
                .map(m -> toDtos(m, attMap))
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public MessageDto findMessageById(UUID messageId, UUID userId) {
        Message message = messageRepository.findByIdWithConversation(messageId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND, messageId));

        UUID conversationId = message.getConversation().getId();

        if (!isParticipant(conversationId, userId)) {
            throw new BusinessException(ErrorCode.NOT_PARTICIPANT);
        }

        List<Attachment> attachments = attachmentRepository.findAllById(message.getAttachments());

        return toDto(message, attachments);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MessageDto> findMessageByText(UUID userId, UUID conversationId, String text, Pageable pageable) {
        if (text.isEmpty() || text.length() > 255) {
            throw new BusinessException(ErrorCode.VALIDATION_EXCEPTION, "text", 1, 255);
        }

        Page<UUID> idsPage = messageRepository.findIds(userId, conversationId, text, pageable);

        List<Message> messages = messageRepository.findAllByIdInWithConversation(idsPage.getContent());

        Map<UUID, Message> messageMap = messages.stream()
                .collect(Collectors.toMap(
                        Message::getId,
                        Function.identity()
                ));

        Set<UUID> allAttIds = messages.stream()
                .flatMap(m -> m.getAttachments() == null ? Stream.empty() : m.getAttachments().stream())
                .collect(Collectors.toSet());

        List<Attachment> attachments = attachmentRepository.findAllById(allAttIds);

        Map<UUID, Attachment> attMap = attachments.stream()
                .collect(Collectors.toMap(
                        Attachment::getId,
                        Function.identity())
                );

        List<MessageDto> dtos = idsPage.getContent().stream()
                .map(messageMap::get)
                .filter(Objects::nonNull)
                .map(m -> toDtos(m, attMap))
                .toList();

        return new PageImpl<>(dtos, pageable, idsPage.getTotalElements());
    }

    @Override
    @Transactional
    @Auditable(action = "DELETE_MESSAGE_FOR_EVERYONE", entityType = "Message")
    public void deleteMessageForEveryone(UUID conversationId, UUID messageId, UUID userId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND, messageId));

        if (!message.getConversation().getId().equals(conversationId)) {
            throw new BusinessException(ErrorCode.MESSAGE_IN_ANOTHER_CHAT);
        }

        if (!message.getFromUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        message.setDeleted(true);
        message.setEditedAt(Instant.now());
        messageRepository.save(message);

        List<Attachment> attachments = attachmentRepository.findAllById(message.getAttachments());

        if (!attachments.isEmpty()) {
            for (Attachment attachment : attachments) {
                try {
                    s3StorageService.deleteFile(attachment.getStorageKey());
                    attachmentRepository.delete(attachment);
                } catch (BusinessException be) {
                    log.warn("Failed to delete attachment", be);
                    return;
                }
            }
        }

        eventPublisher.publishEvent(new MessageDeletedEvent(conversationId, messageId));
    }

    private boolean isParticipant(UUID conversationId, UUID userId) {
        return conversationParticipantRepository.existsByConversationIdAndUserId(conversationId, userId);
    }

    public MessageDto toDto(Message message, List<Attachment> attachments) {
        List<AttachmentDto> attachmentDtos = attachments.stream()
                .map(a -> new AttachmentDto(
                        a.getId(),
                        a.getStorageKey(),
                        s3Service.presignGetUrl(a.getStorageKey(), Duration.ofMinutes(15)),
                        a.getFilename(),
                        a.getContentType(),
                        a.getSize()
                ))
                .toList();

        return new MessageDto(
                message.getId(),
                message.getConversation().getId(),
                message.getFromUserId(),
                message.getContent(),
                attachmentDtos,
                message.getCreatedAt(),
                message.isDeleted()
        );
    }

    public MessageDto toDtos(Message message, Map<UUID, Attachment> attMap) {
        List<AttachmentDto> attDtos = (message.getAttachments() == null) ? List.of() :
                message.getAttachments().stream()
                        .map(attMap::get)
                        .filter(Objects::nonNull)
                        .map(a -> new AttachmentDto(
                                a.getId(),
                                a.getStorageKey(),
                                s3Service.presignGetUrl(a.getStorageKey(), Duration.ofMinutes(15)),
                                a.getFilename(),
                                a.getContentType(),
                                a.getSize()
                        ))
                        .toList();

        return new MessageDto(
                message.getId(),
                message.getConversation().getId(),
                message.getFromUserId(),
                message.getContent(),
                attDtos,
                message.getCreatedAt(),
                message.isDeleted());

    }
}
