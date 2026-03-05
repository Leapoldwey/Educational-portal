package org.example.chatservice.service.impl;

import io.micrometer.core.instrument.Counter;
import org.example.chatservice.dto.conversation.ConversationDto;
import org.example.chatservice.dto.conversation.ConversationRenamedEvent;
import org.example.chatservice.dto.conversation.RenamedConversationDto;
import org.example.chatservice.dto.participant.ParticipantDto;
import org.example.chatservice.entity.Conversation;
import org.example.chatservice.entity.ConversationParticipant;
import org.example.chatservice.enums.ConversationType;
import org.example.chatservice.enums.ParticipantRole;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.mapper.ConversationParticipantMapper;
import org.example.chatservice.metrics.DynamicCounters;
import org.example.chatservice.repository.ConversationParticipantRepository;
import org.example.chatservice.repository.ConversationRepository;
import org.example.chatservice.service.OutboxPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConversationServiceImplTest {

    @Mock
    private DynamicCounters counters;
    @Mock
    private OutboxPublisher outboxPublisher;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private ConversationParticipantMapper conversationParticipantMapper;
    @Mock
    private ConversationParticipantRepository conversationParticipantRepository;
    @Mock
    private Counter counterMock;
    
    @InjectMocks
    ConversationServiceImpl service;

    @Test
    void createConversation_directExisting_returnsExistingDto() {
        // given
        UUID creator = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Set<UUID> parts = Set.of(other);
        Conversation conversation = new Conversation();
        conversation.setId(UUID.randomUUID());
        conversation.setType(ConversationType.DIRECT);
        conversation.setCreatedAt(Instant.now());
        when(conversationRepository.findByDirectKey(anyString())).thenReturn(Optional.of(conversation));
        ConversationParticipant cp = new ConversationParticipant(
                UUID.randomUUID(),
                conversation,
                other,
                ParticipantRole.MEMBER,
                "Other",
                null,
                null,
                false,
                Instant.now()
        );
        when(conversationParticipantRepository.findByConversationId(conversation.getId())).thenReturn(List.of(cp));
        when(conversationParticipantMapper.toDto(any()))
                .thenReturn(new ParticipantDto(
                        UUID.randomUUID(),
                        "name",
                        "someUrl",
                        "Other"));

        // when
        ConversationDto dto = service.createConversation(creator, parts, ConversationType.DIRECT, "title", Collections.emptyMap());

        // then
        assertThat(dto.id()).isEqualTo(conversation.getId());
        verify(conversationRepository).findByDirectKey(anyString());
    }

    @Test
    void renameConversation_notFound_throws() {
        // given
        UUID conversation = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        when(conversationRepository.findById(conversation)).thenReturn(Optional.empty());

        // when / then
        assertThrows(BusinessException.class, () -> service.renameConversation(conversation, actor, "new"));
    }

    @Test
    void renameConversation_notAdmin_throws() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.DIRECT);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(conversationParticipantRepository.isAdmin(conversationId, actor)).thenReturn(false);

        // when / then
        assertThrows(BusinessException.class, () -> service.renameConversation(conversationId, actor, "new"));
    }

    @Test
    void renameConversation_success_updatesAndPublishes() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.GROUP);
        conversation.setTitle("old");
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));

        // when
        RenamedConversationDto dto = service.renameConversation(conversationId, actor, "new");

        // then
        verify(conversationRepository).save(conversation);
        verify(eventPublisher).publishEvent(any(ConversationRenamedEvent.class));
        assertThat(dto.newConversationName()).isEqualTo("new");
    }
}