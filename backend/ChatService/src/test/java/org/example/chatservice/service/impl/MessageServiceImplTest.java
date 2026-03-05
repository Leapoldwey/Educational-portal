package org.example.chatservice.service.impl;

import org.example.chatservice.dto.message.MessageDeletedEvent;
import org.example.chatservice.dto.message.MessageDto;
import org.example.chatservice.dto.message.MessageEditedEvent;
import org.example.chatservice.entity.Attachment;
import org.example.chatservice.entity.Conversation;
import org.example.chatservice.entity.Message;
import org.example.chatservice.enums.AttachmentStatus;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.repository.AttachmentRepository;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.repository.MessageRepository;
import org.example.chatservice.service.S3Service;
import org.example.chatservice.service.S3StorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageServiceImplTest {
    @Mock
    private S3Service s3Service;
    @Mock
    private S3StorageService s3StorageService;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private ConversationParticipantRepository conversationParticipantRepository;

    @InjectMocks
    private MessageServiceImpl service;

    @Test
    void editMessage_notParticipant_throws() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID editorId = UUID.randomUUID();
        when(conversationParticipantRepository
                .existsByConversationIdAndUserId(conversationId, editorId)).thenReturn(false);

        // when / then
        assertThrows(BusinessException.class,
                () -> service.editMessage(conversationId, messageId, editorId, "x"));
    }

    @Test
    void editMessage_dataIsValid_updatesAndPublishes() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID editorId = UUID.randomUUID();
        when(conversationParticipantRepository.existsByConversationIdAndUserId(conversationId, editorId))
                .thenReturn(true);
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        Message message = new Message(
                messageId,
                conversation,
                editorId,
                "old",
                List.of(),
                Instant.now(),
                Instant.now(),
                false
        );
        when(messageRepository.findByIdWithConversation(messageId)).thenReturn(Optional.of(message));
        when(attachmentRepository.findAllById(any())).thenReturn(Collections.emptyList());

        // when
        MessageDto dto = service.editMessage(conversationId, messageId, editorId, "new");

        // then
        verify(messageRepository).save(message);
        verify(eventPublisher).publishEvent(any(MessageEditedEvent.class));
        assertThat(dto.content()).isEqualTo("new");
    }

    @Test
    void deleteMessageForEveryone_messageAndRulesExists_deletesAttachmentsAndPublishes() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Message message = new Message();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        message.setConversation(conversation);
        message.setId(messageId);
        message.setFromUserId(userId);
        message.setDeleted(false);
        message.setCreatedAt(Instant.now());

        when(messageRepository.findById(messageId)).thenReturn(Optional.of(message));
        Attachment att = new Attachment(
                UUID.randomUUID(),
                conversationId,
                userId,
                "k",
                "f",
                "image/png",
                10L,
                AttachmentStatus.VERIFIED,
                Instant.now(),
                Instant.now(),
                ""
        );
        when(attachmentRepository.findAllById(message.getAttachments())).thenReturn(List.of(att));

        // when
        service.deleteMessageForEveryone(conversationId, messageId, userId);

        // then
        verify(messageRepository).save(message);
        verify(s3StorageService).deleteFile(att.getStorageKey());
        verify(attachmentRepository).delete(att);
        verify(eventPublisher).publishEvent(any(MessageDeletedEvent.class));
    }

    @Test
    void deleteMessageForEveryone_s3DeleteFails_warnsAndReturns() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Message message = new Message();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        message.setConversation(conversation);
        message.setId(messageId);
        message.setFromUserId(userId);
        message.setDeleted(false);
        message.setCreatedAt(Instant.now());
        when(messageRepository.findById(messageId)).thenReturn(Optional.of(message));
        Attachment att = new Attachment(
                UUID.randomUUID(),
                conversationId,
                userId,
                "k",
                "f",
                "image/png",
                10L,
                AttachmentStatus.VERIFIED,
                Instant.now(),
                Instant.now(),
                ""
        );
        when(attachmentRepository.findAllById(message.getAttachments())).thenReturn(List.of(att));
        doThrow(new BusinessException(ErrorCode.FILE_NOT_DELETED)).when(s3StorageService).deleteFile(att.getStorageKey());

        // when
        service.deleteMessageForEveryone(conversationId, messageId, userId);

        // then
        verify(s3StorageService).deleteFile(att.getStorageKey());
        verify(attachmentRepository, never()).delete(any());
        verify(eventPublisher, never()).publishEvent(any(MessageDeletedEvent.class));
    }
}