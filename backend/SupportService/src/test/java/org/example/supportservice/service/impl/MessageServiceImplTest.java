package org.example.supportservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.supportservice.dto.message.MessageDto;
import org.example.supportservice.dto.message.SendingMessage;
import org.example.supportservice.entity.Message;
import org.example.supportservice.enums.Role;
import org.example.supportservice.mapper.MessageMapper;
import org.example.supportservice.metrics.DynamicCounters;
import org.example.supportservice.repository.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private MessageMapper messageMapper;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private Counter counter;

    @InjectMocks
    private MessageServiceImpl messageService;

    private UUID messageId;
    private UUID ticketId;
    private UUID userId;
    private Pageable pageable;

    @BeforeEach
    void init() {
        ticketId = UUID.randomUUID();
        userId = UUID.randomUUID();
        messageId = UUID.randomUUID();
        pageable = PageRequest.of(0, 10);
    }

    @Test
    void sendMessage_dataIsValid_created() {
        //given
        SendingMessage sendingMessage = new SendingMessage("someContent");
        MessageDto messageDto = new MessageDto(
                messageId,
                ticketId,
                userId,
                Role.USER,
                "someContent",
                Instant.now()
        );
        when(messageMapper.toDto(any(Message.class))).thenReturn(messageDto);
        when(counters.counter(
                eq("support.service.message.processed_total"),
                any(Tags.class)
        )).thenReturn(counter);

        //when
        MessageDto actual = messageService.sendMessage(ticketId, userId, sendingMessage, false);

        //then
        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository, times(1)).save(captor.capture());
        Message saved = captor.getValue();
        assertNotNull(saved.getId());
        assertEquals(sendingMessage.content(), saved.getContent());
        assertEquals(ticketId, saved.getTicketId());
        assertEquals(userId, saved.getAuthorId());
        assertEquals(Role.USER, saved.getAuthorRole());
        assertNotNull(saved.getCreatedAt());
        verify(counter, times(1)).increment();
        assertSame(messageDto, actual);
        verify(messageMapper, times(1)).toDto(saved);
    }

    @Test
    void sendMessage_adminRole_setSupportRole() {
        //given
        SendingMessage sendingMessage = new SendingMessage("someContent");
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counter);
        when(messageMapper.toDto(any(Message.class))).thenReturn(new MessageDto(
                messageId, ticketId, userId, Role.USER, "someContent", Instant.now()
        ));

        //when
        messageService.sendMessage(ticketId, userId, sendingMessage, true);

        //then
        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository).save(captor.capture());
        Message saved = captor.getValue();
        assertEquals(Role.SUPPORT, saved.getAuthorRole());
    }

    @Test
    void findAllMessagesByTicket_returnsMappedPage() {
        //given
        Message message = new Message(
                messageId,
                ticketId,
                userId,
                Role.USER,
                "one",
                Instant.now()
        );
        Page<Message> page = new PageImpl<>(List.of(message), pageable, 1);
        MessageDto messageDto = new MessageDto(
                messageId,
                ticketId,
                userId,
                Role.USER,
                "someContent",
                Instant.now()
        );
        when(messageRepository.findMessageByTicketId(ticketId, pageable)).thenReturn(page);
        when(messageMapper.toDto(message)).thenReturn(messageDto);

        //when
        Page<MessageDto> result = messageService.findAllMessagesByTicket(ticketId, pageable);

        //then
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(messageDto, result.getContent().get(0));
        verify(messageRepository, times(1)).findMessageByTicketId(ticketId, pageable);
        verify(messageMapper, times(1)).toDto(message);
    }
}