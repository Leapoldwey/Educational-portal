package org.example.supportservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.supportservice.dto.ticket.CreatedTicket;
import org.example.supportservice.dto.ticket.CreatingTicket;
import org.example.supportservice.dto.ticket.TicketDto;
import org.example.supportservice.entity.Message;
import org.example.supportservice.entity.Ticket;
import org.example.supportservice.enums.Role;
import org.example.supportservice.enums.TicketStatus;
import org.example.supportservice.exception.BusinessException;
import org.example.supportservice.mapper.TicketMapper;
import org.example.supportservice.metrics.DynamicCounters;
import org.example.supportservice.repository.MessageRepository;
import org.example.supportservice.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private TicketMapper ticketMapper;
    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private Counter counter;

    @InjectMocks
    private TicketServiceImpl sut;

    private UUID userId;
    private UUID ticketId;
    private UUID assignedTicketId;
    private Pageable pageable;

    @BeforeEach
    void init() {
        userId = UUID.randomUUID();
        ticketId = UUID.randomUUID();
        assignedTicketId = UUID.randomUUID();
        pageable = PageRequest.of(0, 10);
    }

    @Test
    void create_dataIsValid_created() {
        //given
        CreatingTicket creatingTicket = new CreatingTicket(
                "subject",
                "someMessage"
        );
        CreatedTicket createdTicket = new CreatedTicket(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.OPEN,
                Instant.now()
        );
        when(counters.counter(
                eq("support.service.ticket.processed_total"),
                any(Tags.class)
        )).thenReturn(counter);
        when(ticketMapper.toCreatedDto(any(Ticket.class))).thenReturn(createdTicket);

        //when
        CreatedTicket actual = sut.createTicket(userId, creatingTicket);

        //then
        ArgumentCaptor<Ticket> ticketCaptor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository, times(1)).save(ticketCaptor.capture());
        Ticket savedTicket = ticketCaptor.getValue();
        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository, times(1)).save(messageCaptor.capture());
        Message savedMessage = messageCaptor.getValue();
        assertNotNull(savedTicket.getId());
        assertEquals(creatingTicket.subject(), savedTicket.getSubject());
        assertEquals(userId, savedTicket.getUserId());
        assertEquals(TicketStatus.OPEN, savedTicket.getStatus());
        assertNotNull(savedTicket.getCreatedAt());
        assertEquals(savedTicket.getId(), savedMessage.getTicketId());
        assertEquals(userId, savedMessage.getAuthorId());
        assertEquals(Role.USER, savedMessage.getAuthorRole());
        assertEquals(creatingTicket.message(), savedMessage.getContent());
        assertNotNull(savedMessage.getCreatedAt());
        verify(counter, times(1)).increment();
        assertSame(createdTicket, actual);
        verify(ticketMapper, times(1)).toCreatedDto(savedTicket);
    }

    @Test
    void takeTicket_ticketExists_assignedAndInProgress() {
        //given
        Ticket existing = new Ticket(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.OPEN,
                Instant.now(),
                null,
                null
        );
        TicketDto ticketDto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.OPEN,
                Instant.now(),
                null,
                null
        );
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(existing));
        when(ticketMapper.toDto(existing)).thenReturn(ticketDto);
        when(counters.counter(eq("support.service.ticket.processed_total"), any(Tags.class))).thenReturn(counter);

        //when
        TicketDto actual = sut.takeTicket(userId, ticketId);

        //then
        assertEquals(userId, existing.getAssignedToId());
        assertEquals(TicketStatus.IN_PROGRESS, existing.getStatus());
        assertNotNull(existing.getUpdatedAt());
        verify(ticketRepository, times(1)).save(existing);
        verify(counter, times(1)).increment();
        assertSame(ticketDto, actual);
        verify(ticketMapper, times(1)).toDto(existing);
    }

    @Test
    void takeTicket_ticketNotFound_throwBusinessException() {
        //given
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () -> sut.takeTicket(userId, ticketId));
        verify(ticketRepository, times(1)).findById(ticketId);
        verify(ticketRepository, never()).save(any());
        verify(counters, never()).counter(anyString(), any(Tags.class));
    }

    @Test
    void closeTicket_ticketExists_closed() {
        //given
        Ticket existing = new Ticket(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.IN_PROGRESS,
                Instant.now(),
                null,
                null
        );
        TicketDto ticketDto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.IN_PROGRESS,
                Instant.now(),
                null,
                null
        );
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(existing));
        when(ticketMapper.toDto(existing)).thenReturn(ticketDto);
        when(counters.counter(eq("support.service.ticket.processed_total"), any(Tags.class))).thenReturn(counter);

        //when
        TicketDto actual = sut.closeTicket(userId, ticketId);

        //then
        assertEquals(TicketStatus.CLOSED, existing.getStatus());
        assertNotNull(existing.getClosedAt());
        verify(ticketRepository, times(1)).save(existing);
        verify(counter, times(1)).increment();
        assertSame(ticketDto, actual);
        verify(ticketMapper, times(1)).toDto(existing);
    }

    @Test
    void closeTicket_ticketNotFound_throwBusinessException() {
        //given
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () -> sut.closeTicket(userId, ticketId));
        verify(ticketRepository, times(1)).findById(ticketId);
        verify(ticketRepository, never()).save(any());
        verify(counters, never()).counter(anyString(), any(Tags.class));
    }

    @Test
    void findAllTickets_returnsMappedPage() {
        Ticket ticket = new Ticket();
        TicketDto ticketDto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.IN_PROGRESS,
                Instant.now(),
                null,
                null
        );
        Page<Ticket> page = new PageImpl<>(List.of(ticket), pageable, 1);
        when(ticketRepository.findAll(pageable)).thenReturn(page);
        when(ticketMapper.toDto(ticket)).thenReturn(ticketDto);

        Page<TicketDto> actual = sut.findAllTickets(pageable);

        assertEquals(1, actual.getTotalElements());
        assertEquals(ticketDto, actual.getContent().get(0));
        verify(ticketRepository, times(1)).findAll(pageable);
        verify(ticketMapper, times(1)).toDto(ticket);
    }

    @Test
    void findTicketsByUserId_returnsMappedPage() {
        //given
        Ticket ticket = new Ticket();
        TicketDto ticketDto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.IN_PROGRESS,
                Instant.now(),
                null,
                null
        );
        Page<Ticket> page = new PageImpl<>(List.of(ticket), pageable, 1);
        when(ticketRepository.findTicketsByUserId(userId, pageable)).thenReturn(page);
        when(ticketMapper.toDto(ticket)).thenReturn(ticketDto);

        //when
        Page<TicketDto> actual = sut.findTicketsByUserId(userId, pageable);

        //then
        assertEquals(1, actual.getTotalElements());
        assertEquals(ticketDto, actual.getContent().get(0));
        verify(ticketRepository, times(1)).findTicketsByUserId(userId, pageable);
        verify(ticketMapper, times(1)).toDto(ticket);
    }

    @Test
    void findMyTickets_returnsMappedPage() {
        //given
        Ticket ticket = new Ticket();
        TicketDto ticketDto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.IN_PROGRESS,
                Instant.now(),
                null,
                null
        );
        Page<Ticket> page = new PageImpl<>(List.of(ticket), pageable, 1);
        when(ticketRepository.findTicketsByUserId(userId, pageable)).thenReturn(page);
        when(ticketMapper.toDto(ticket)).thenReturn(ticketDto);

        //when
        Page<TicketDto> actual = sut.findMyTickets(userId, pageable);

        //then
        assertEquals(1, actual.getTotalElements());
        assertEquals(ticketDto, actual.getContent().get(0));
        verify(ticketRepository, times(1)).findTicketsByUserId(userId, pageable);
        verify(ticketMapper, times(1)).toDto(ticket);
    }

    @Test
    void findInProgressTickets_returnsMappedPage() {
        //given
        Ticket ticket = new Ticket();
        TicketDto ticketDto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.IN_PROGRESS,
                Instant.now(),
                null,
                null
        );
        Page<Ticket> page = new PageImpl<>(List.of(ticket), pageable, 1);
        when(ticketRepository.findTicketByAssignedToIdAndStatusInProgress(userId, pageable)).thenReturn(page);
        when(ticketMapper.toDto(ticket)).thenReturn(ticketDto);

        //when
        Page<TicketDto> actual = sut.findInProgressTickets(userId, pageable);

        //then
        assertEquals(1, actual.getTotalElements());
        assertEquals(ticketDto, actual.getContent().get(0));
        verify(ticketRepository, times(1)).findTicketByAssignedToIdAndStatusInProgress(userId, pageable);
        verify(ticketMapper, times(1)).toDto(ticket);
    }

    @Test
    void findAllOpenTickets_returnsMappedPage() {
        //given
        Ticket ticket = new Ticket();
        TicketDto ticketDto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "subject",
                TicketStatus.IN_PROGRESS,
                Instant.now(),
                null,
                null
        );
        Page<Ticket> page = new PageImpl<>(List.of(ticket), pageable, 1);
        when(ticketRepository.findOpenTickets(pageable)).thenReturn(page);
        when(ticketMapper.toDto(ticket)).thenReturn(ticketDto);

        //when
        Page<TicketDto> actual = sut.findAllOpenTickets(pageable);

        //then
        assertEquals(1, actual.getTotalElements());
        assertEquals(ticketDto, actual.getContent().get(0));
        verify(ticketRepository, times(1)).findOpenTickets(pageable);
        verify(ticketMapper, times(1)).toDto(ticket);
    }
}