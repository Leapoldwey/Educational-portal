package org.example.chatservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chatservice.dto.message.*;
import org.example.chatservice.entity.Attachment;
import org.example.chatservice.entity.Message;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.repository.AttachmentRepository;
import org.example.chatservice.repository.MessageRepository;
import org.example.chatservice.service.S3Service;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageEventListener {
    private final S3Service s3Service;
    private final MessageRepository messageRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final AttachmentRepository attachmentRepository;

    @Async("wsTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMessageCreated(MessageCreatedEvent event) {
        Message message = messageRepository.findByIdWithConversation(event.messageId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MESSAGE_NOT_FOUND, event.messageId()));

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

        ChatMessageDto payload = new ChatMessageDto(
                message.getId(),
                message.getConversation().getId(),
                message.getContent(),
                event.tempId(),
                message.getFromUserId(),
                message.getCreatedAt(),
                attachmentDtos
        );

        String destination = "/topic/conversation." + message.getConversation().getId();

        messagingTemplate.convertAndSend(destination, payload);

        if (event.tempId() != null) {
            messagingTemplate.convertAndSendToUser(
                    message.getFromUserId().toString(),
                    "/queue/ack",
                    Map.of("tempId", event.tempId(), "messageId", message.getId())
            );

            log.info("message sent successfully");
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMessageEdited(MessageEditedEvent event) {
        log.info("start processing WebSocket notification for message");

        String destination = String.format("/topic/conversation.%s.edited", event.conversationId().toString());

        messagingTemplate.convertAndSend(
                destination,
                Map.of(
                        "messageId", event.messageId(),
                        "editorId", event.editorId(),
                        "editedAt", event.editedAt()
                )
        );

        log.info("message edited successfully");
    }

    @Async("wsTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMessageDeleted(MessageDeletedEvent event) {
        Map<String, Object> payload = Map.of(
                "messageId", event.messageId(),
                "conversationId", event.conversationId()
        );

        String destination = "/topic/conversation." + event.conversationId();
        messagingTemplate.convertAndSend(destination, Map.of("type", "MESSAGE_DELETED", "data", payload));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMessageRead(ReadEvent readEvent) {
        messagingTemplate.convertAndSend("/topic/conversation." + readEvent.conversationId() + ".read",
                Map.of("userId", readEvent.userId(), "messageId", readEvent.messageId()));

        log.info("message read successfully");
    }
}
