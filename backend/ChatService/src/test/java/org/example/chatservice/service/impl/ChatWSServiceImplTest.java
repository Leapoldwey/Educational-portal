package org.example.chatservice.service.impl;

import io.micrometer.core.instrument.Counter;
import org.example.chatservice.dto.message.*;
import org.example.chatservice.entity.Attachment;
import org.example.chatservice.entity.Conversation;
import org.example.chatservice.entity.ConversationParticipant;
import org.example.chatservice.entity.Message;
import org.example.chatservice.enums.AttachmentStatus;
import org.example.chatservice.enums.ParticipantRole;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.metrics.DynamicCounters;
import org.example.chatservice.repository.AttachmentRepository;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.repository.MessageRepository;
import org.example.chatservice.repository.MessageStatusRepository;
import org.example.chatservice.service.OutboxPublisher;
import org.example.chatservice.service.S3Service;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatWSServiceImplTest {
    @Mock
    private S3Service s3Service;
    @Mock
    private DynamicCounters counters;
    @Mock
    private OutboxPublisher outboxPublisher;
    @Mock
    private MessageRepository messageRepository;
    @Mock 
    private SimpMessagingTemplate messagingTemplate;
    @Mock 
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private MessageStatusRepository messageStatusRepository;
    @Mock
    private ConversationParticipantRepository conversationParticipantRepository;

    @InjectMocks
    ChatWSServiceImpl service;

    @Test
    void saveMessage_notParticipant_throws() {
        // given
        UUID userId = UUID.randomUUID();
        SendMessageRequest req = mock(SendMessageRequest.class);
        when(req.conversationId()).thenReturn(UUID.randomUUID());
        when(conversationParticipantRepository.findActiveByConversationIdAndUserId(any(), eq(userId)))
                .thenReturn(Optional.empty());

        // when / then
        assertThrows(BusinessException.class, () -> service.saveMessage(req, userId));
    }

    @Test
    void saveMessage_valid_flow() {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID tempId = UUID.randomUUID();
        SendMessageRequest req = mock(SendMessageRequest.class);
        when(req.conversationId()).thenReturn(conversationId);
        when(req.content()).thenReturn("hello");
        when(req.attachmentKeys()).thenReturn(List.of(UUID.randomUUID()));
        when(req.tempId()).thenReturn(String.valueOf(tempId));
        Conversation conv = new Conversation();
        conv.setId(conversationId);
        ConversationParticipant cp = new ConversationParticipant(
                UUID.randomUUID(), 
                conv, 
                userId, 
                ParticipantRole.MEMBER,
                "Me",
                null
                , null, 
                false, 
                Instant.now()
        );
        when(conversationParticipantRepository.findActiveByConversationIdAndUserId(conversationId, userId))
                .thenReturn(Optional.of(cp));
        when(conversationParticipantRepository.findUserIdsByConversationId(conversationId))
                .thenReturn(List.of(userId, UUID.randomUUID()));
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId(messageId);
            return m;
        });
        Attachment att = new Attachment(
                UUID.randomUUID(), 
                conversationId, 
                userId, 
                "k", 
                "file", 
                "image/png", 
                10L, 
                AttachmentStatus.VERIFIED, 
                Instant.now(),
                Instant.now(),
                ""
        );
        when(attachmentRepository.findAllById(any())).thenReturn(List.of(att));
        when(s3Service.presignGetUrl(anyString(), any(Duration.class))).thenReturn("https://get");
        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);

        // when
        MessageDto dto = service.saveMessage(req, userId);

        // then
        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository).save(messageCaptor.capture());
        Message saved = messageCaptor.getValue();
        assertThat(saved.getContent()).isEqualTo("hello");
        verify(messageStatusRepository).saveAll(any());
        verify(eventPublisher).publishEvent(any(MessageCreatedEvent.class));
        verify(outboxPublisher).saveMessage(eq(userId), eq(saved.getId()), anyString(), anyList());
        assertThat(dto.id()).isEqualTo(saved.getId());
        assertThat(dto.attachments()).isNotEmpty();
        verify(s3Service).presignGetUrl(att.getStorageKey(), Duration.ofMinutes(15));
    }

    @Test
    void markAsRead_valid_updatesAndPublishes() {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        ReadReceiptDto receiptDto = mock(ReadReceiptDto.class);
        when(receiptDto.messageId()).thenReturn(messageId);
        when(receiptDto.conversationId()).thenReturn(conversationId);
        org.example.chatservice.entity.Message last = new Message();
        last.setId(messageId);
        last.setCreatedAt(Instant.now());
        when(messageRepository.findById(messageId)).thenReturn(Optional.of(last));
        Conversation conv = new Conversation();
        conv.setId(conversationId);
        ConversationParticipant cp = new ConversationParticipant(
                UUID.randomUUID(), 
                conv, 
                userId, 
                ParticipantRole.MEMBER, 
                "me", 
                null, 
                null, 
                false,
                Instant.now()
        );
        when(conversationParticipantRepository
                .findActiveByConversationIdAndUserId(conversationId, userId)).thenReturn(Optional.of(cp));

        // when
        service.markAsRead(receiptDto, userId);

        // then
        verify(conversationParticipantRepository).save(cp);
        verify(messageStatusRepository).markReadUpTo(conversationId, userId, last.getCreatedAt());
        verify(eventPublisher).publishEvent(any(ReadEvent.class));
    }

    @Test
    void typing_sendsTyping() {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        TypingDto dto = new TypingDto(conversationId, null, true);

        // when
        service.typing(dto, userId);

        // then
        ArgumentCaptor<String> destinationCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<TypingDto> dtoCaptor = ArgumentCaptor.forClass(TypingDto.class);

        verify(messagingTemplate).convertAndSend(destinationCaptor.capture(), dtoCaptor.capture());

        assertEquals("/topic/conversation." + conversationId + ".typing", destinationCaptor.getValue());
        assertEquals(userId, dtoCaptor.getValue().userId());
    }
}