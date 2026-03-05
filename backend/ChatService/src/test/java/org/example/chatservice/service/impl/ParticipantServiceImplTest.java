package org.example.chatservice.service.impl;

import org.example.chatservice.dto.participant.*;
import org.example.chatservice.entity.Conversation;
import org.example.chatservice.entity.ConversationParticipant;
import org.example.chatservice.enums.ConversationType;
import org.example.chatservice.enums.ParticipantRole;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.mapper.ConversationParticipantMapper;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParticipantServiceImplTest {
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

    @InjectMocks
    ParticipantServiceImpl service;

    @Test
    void addParticipant_convNotFound_throws() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AddParticipantRequest req = mock(AddParticipantRequest.class);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.empty());

        // when / then
        assertThrows(BusinessException.class, () -> service.addParticipant(conversationId, userId, req));
    }

    @Test
    void addParticipant_notParticipant_throws() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AddParticipantRequest req = mock(AddParticipantRequest.class);
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.GROUP);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(conversationParticipantRepository.existsByConversationIdAndUserId(conversationId, userId))
                .thenReturn(false);

        // when / then
        assertThrows(BusinessException.class, () -> service.addParticipant(conversationId, userId, req));
    }

    @Test
    void addParticipant_dataIsValid_savesAndPublishes() {
        // given
        UUID conversationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID newUser = UUID.randomUUID();
        AddParticipantRequest req = mock(AddParticipantRequest.class);
        Map<UUID, ParticipantSnapshot> map = Map.of(newUser, new ParticipantSnapshot("New", "a"));
        when(req.participants()).thenReturn(map);
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.GROUP);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(conversationParticipantRepository.existsByConversationIdAndUserId(conversationId, userId))
                .thenReturn(true);
        when(conversationParticipantMapper.toDto(any()))
                .thenReturn(new ParticipantDto(
                        UUID.randomUUID(),
                        "name",
                        "url",
                        ParticipantRole.MEMBER.name())
                );

        // when
        List<ParticipantDto> res = service.addParticipant(conversationId, userId, req);

        // then
        verify(conversationParticipantRepository).saveAll(any());
        verify(eventPublisher).publishEvent(any(ParticipantsAddedEvent.class));
        verify(outboxPublisher).addParticipantEvent(any(), any(), anyString(), anyList());
        assertThat(res).isNotEmpty();
    }

    @Test
    void changeParticipantRole_convNotFound_throws() {
        //give
        UUID conversationId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.empty());

        //when /then
        assertThrows(BusinessException.class,
                () -> service.changeParticipantRole(conversationId, actorId, UUID.randomUUID(), ParticipantRole.ADMIN));
    }

    @Test
    void changeParticipantRole_notGroup_throws() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.DIRECT);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));

        //when /then
        assertThrows(BusinessException.class, () ->
                service.changeParticipantRole(conversationId, actorId, UUID.randomUUID(), ParticipantRole.ADMIN));
    }

    @Test
    void changeParticipantRole_actorNotAdmin_throws() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.GROUP);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(conversationParticipantRepository.isAdmin(conversationId, actorId)).thenReturn(false);

        //when / then
        assertThrows(BusinessException.class, () ->
                service.changeParticipantRole(conversationId, actorId, UUID.randomUUID(), ParticipantRole.ADMIN));
    }

    @Test
    void changeParticipantRole_sameRole_noOp() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID targetUser = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.GROUP);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(conversationParticipantRepository.isAdmin(conversationId, actorId)).thenReturn(true);
        ConversationParticipant target = new ConversationParticipant(
                UUID.randomUUID(),
                conversation,
                targetUser,
                ParticipantRole.MEMBER,
                "name",
                null,
                null,
                false,
                Instant.now()
        );
        when(conversationParticipantRepository.findActiveByConversationIdAndUserId(conversationId, targetUser))
                .thenReturn(Optional.of(target));

        //when
        service.changeParticipantRole(conversationId, actorId, targetUser, ParticipantRole.MEMBER);

        //then
        verify(conversationParticipantRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void changeParticipantRole_demoteLastAdmin_throws() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID targetUser = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.GROUP);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(conversationParticipantRepository.isAdmin(conversationId, actorId)).thenReturn(true);
        ConversationParticipant target = new ConversationParticipant(
                UUID.randomUUID(),
                conversation,
                targetUser,
                ParticipantRole.ADMIN,
                "name",
                null,
                null,
                false,
                Instant.now()
        );
        when(conversationParticipantRepository.findActiveByConversationIdAndUserId(conversationId, targetUser))
                .thenReturn(Optional.of(target));
        when(conversationParticipantRepository.countAdmins(conversationId)).thenReturn(1L);

        //when / then
        assertThrows(BusinessException.class, () ->
                service.changeParticipantRole(conversationId, actorId, targetUser, ParticipantRole.MEMBER));
    }

    @Test
    void changeParticipantRole_success_changesAndPublishes() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID targetUser = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setType(ConversationType.GROUP);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(conversationParticipantRepository.isAdmin(conversationId, actorId)).thenReturn(true);
        ConversationParticipant target = new ConversationParticipant(
                UUID.randomUUID(),
                conversation,
                targetUser,
                ParticipantRole.MEMBER,
                "name",
                null,
                null,
                false,
                Instant.now()
        );
        when(conversationParticipantRepository.findActiveByConversationIdAndUserId(conversationId, targetUser))
                .thenReturn(Optional.of(target));

        //when
        service.changeParticipantRole(conversationId, actorId, targetUser, ParticipantRole.ADMIN);

        //then
        verify(conversationParticipantRepository).save(target);
        verify(eventPublisher).publishEvent(any(ParticipantRoleChangedEvent.class));
    }

    @Test
    void removeParticipant_notAdmin_throws() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        when(conversationParticipantRepository.isAdmin(conversationId, adminId)).thenReturn(false);

        //when / then
        assertThrows(BusinessException.class, () ->
                service.removeParticipant(conversationId, adminId, UUID.randomUUID()));
    }

    @Test
    void removeParticipant_targetNotFound_throws() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        when(conversationParticipantRepository.isAdmin(conversationId, adminId)).thenReturn(true);
        when(conversationParticipantRepository.findByConversationIdAndUserId(conversationId, targetUserId))
                .thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () ->
                service.removeParticipant(conversationId, adminId, targetUserId));
    }

    @Test
    void removeParticipant_lastAdmin_throws() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        when(conversationParticipantRepository.isAdmin(conversationId, adminId)).thenReturn(true);
        ConversationParticipant targetEnt = new ConversationParticipant(
                UUID.randomUUID(),
                new Conversation(),
                targetId,
                ParticipantRole.ADMIN,
                "name",
                null,
                null,
                false,
                Instant.now()
        );
        when(conversationParticipantRepository.findByConversationIdAndUserId(conversationId, targetId))
                .thenReturn(Optional.of(targetEnt));
        when(conversationParticipantRepository.countAdmins(conversationId)).thenReturn(1L);

        //when / then
        assertThrows(BusinessException.class, () ->
                service.removeParticipant(conversationId, adminId, targetId));
    }

    @Test
    void removeParticipant_success_setsDeletedAndPublishes() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        when(conversationParticipantRepository.isAdmin(conversationId, adminId)).thenReturn(true);
        ConversationParticipant targetEnt = new ConversationParticipant(UUID.randomUUID(), new Conversation(), target, ParticipantRole.MEMBER, "x", null, null, false, Instant.now());
        when(conversationParticipantRepository.findByConversationIdAndUserId(conversationId, target)).thenReturn(Optional.of(targetEnt));

        //when
        service.removeParticipant(conversationId, adminId, target);

        //then
        assertThat(targetEnt.isDeletedForUser()).isTrue();
        verify(conversationParticipantRepository).save(targetEnt);
        verify(eventPublisher).publishEvent(any(ParticipantRemovedEvent.class));
    }
}