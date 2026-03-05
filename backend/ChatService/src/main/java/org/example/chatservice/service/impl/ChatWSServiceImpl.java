package org.example.chatservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.chatservice.aop.Auditable;
import org.example.chatservice.dto.message.*;
import org.example.chatservice.entity.Attachment;
import org.example.chatservice.entity.ConversationParticipant;
import org.example.chatservice.entity.Message;
import org.example.chatservice.entity.MessageStatus;
import org.example.chatservice.enums.MessageDeliveryStatus;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.metrics.DynamicCounters;
import org.example.chatservice.repository.AttachmentRepository;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.repository.MessageRepository;
import org.example.chatservice.repository.MessageStatusRepository;
import org.example.chatservice.service.ChatWSService;
import org.example.chatservice.service.OutboxPublisher;
import org.example.chatservice.service.S3Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatWSServiceImpl implements ChatWSService {
    private final S3Service s3Service;
    private final DynamicCounters counters;
    private final OutboxPublisher outboxPublisher;
    private final MessageRepository messageRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final AttachmentRepository attachmentRepository;
    private final MessageStatusRepository messageStatusRepository;
    private final ConversationParticipantRepository conversationParticipantRepository;

    @Override
    @Transactional
    @Auditable(action = "SAVED_MESSAGE", entityType = "Message")
    public MessageDto saveMessage(SendMessageRequest request, UUID userId) {

        ConversationParticipant cp = conversationParticipantRepository
                .findActiveByConversationIdAndUserId(request.conversationId(), userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_PARTICIPANT));


        Message message = new Message();
        message.setId(UUID.randomUUID());
        message.setConversation(cp.getConversation());
        message.setFromUserId(userId);
        message.setContent(request.content());
        message.setCreatedAt(Instant.now());
        message.setAttachments(request.attachmentKeys());

        messageRepository.save(message);


        cp.setLastReadMessageId(message.getId());
        conversationParticipantRepository.save(cp);


        List<UUID> participants = conversationParticipantRepository
                .findUserIdsByConversationId(request.conversationId());


        List<MessageStatus> statuses = participants.stream()
                .filter(uid -> !uid.equals(userId))
                .map(uid -> new MessageStatus(
                        UUID.randomUUID(),
                        message,
                        uid,
                        MessageDeliveryStatus.SENT,
                        Instant.now()))
                .collect(Collectors.toList());

        if (!statuses.isEmpty()) {
            messageStatusRepository.saveAll(statuses);
        }

        eventPublisher.publishEvent(new MessageCreatedEvent(message.getId(), request.tempId()));

        outboxPublisher.saveMessage(
                userId,
                message.getId(),
                cp.getDisplayName(),
                participants
        );

        counters.counter(
                "chat.service.message.processed_total",
                Tags.of("entity", "message",
                        "operation", "sent")
        ).increment();

        List<Attachment> attachments = attachmentRepository.findAllById(message.getAttachments());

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

    @Override
    @Transactional
    public void markAsRead(ReadReceiptDto readReceiptDto, UUID userId) {
        Message lastMessage = messageRepository.findById(readReceiptDto.messageId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND, readReceiptDto.messageId()));

        ConversationParticipant cp = conversationParticipantRepository
                .findActiveByConversationIdAndUserId(readReceiptDto.conversationId(), userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONVERSATION_PARTICIPANT_NOT_FOUND));
        cp.setLastReadMessageId(readReceiptDto.messageId());

        conversationParticipantRepository.save(cp);

        messageStatusRepository.markReadUpTo(readReceiptDto.conversationId(), userId, lastMessage.getCreatedAt());

        eventPublisher.publishEvent(new ReadEvent(readReceiptDto.conversationId(), userId, readReceiptDto.messageId()));
    }

    @Override
    public void typing(TypingDto typingDto, UUID userId) {
        TypingDto out = new TypingDto(
                typingDto.conversationId(), userId, typingDto.typing()
        );
        messagingTemplate.convertAndSend("/topic/conversation." + typingDto.conversationId() + ".typing", out);
    }
}
