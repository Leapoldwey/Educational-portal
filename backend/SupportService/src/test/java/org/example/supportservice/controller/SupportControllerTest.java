package org.example.supportservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.supportservice.dto.message.MessageDto;
import org.example.supportservice.dto.message.SendingMessage;
import org.example.supportservice.dto.ticket.CreatedTicket;
import org.example.supportservice.dto.ticket.CreatingTicket;
import org.example.supportservice.dto.ticket.TicketDto;
import org.example.supportservice.enums.Role;
import org.example.supportservice.enums.TicketStatus;
import org.example.supportservice.security.SecurityConfig;
import org.example.supportservice.service.MessageService;
import org.example.supportservice.service.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = SupportController.class)
class SupportControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketService ticketService;
    @MockitoBean
    private MessageService messageService;

    @Autowired
    private ObjectMapper objectMapper;

    private UUID userId;
    private UUID ticketId;
    private UUID assignedTicketId;
    private UUID messageId;

    @BeforeEach
    void init() {
        userId = UUID.randomUUID();
        ticketId = UUID.randomUUID();
        assignedTicketId = UUID.randomUUID();
        messageId = UUID.randomUUID();
    }

    @Test
    void createTicket_valid_created() throws Exception {
        //given
        CreatingTicket creating = new CreatingTicket(
                "i need a help",
                "i have a problem with site"
        );
        CreatedTicket created = new CreatedTicket(
                ticketId,
                userId,
                assignedTicketId,
                "i need a help",
                TicketStatus.OPEN,
                Instant.now()
        );
        when(ticketService.createTicket(any(UUID.class), any(CreatingTicket.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/supports/tickets")
                        .content(objectMapper.writeValueAsString(creating))
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        verify(ticketService).createTicket(eq(userId), any(CreatingTicket.class));
    }

    @Test
    void createTicket_bindingErrors_assertThrowsWhenDirectlyInvoked() throws Exception {
        //given
        CreatingTicket creating = new CreatingTicket(
                "i need a helpi need a helpi need a helpi need a helpi need a helpi need a helpi need a help" +
                        "i need a helpi need a helpi need a helpi need a helpi need a helpi need a helpi need a help" +
                        "i need a helpi need a helpi need a helpi need a helpi need a helpi need a helpi need a help",
                "i have a problem with site"
        );

        //when /then
        mockMvc.perform(post("/api/v1/supports/tickets")
                        .content(objectMapper.writeValueAsString(creating))
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isBadRequest());
        verify(ticketService, never()).createTicket(any(), any());
    }

    @Test
    void createTicket_bindingErrors_returnThrows() throws Exception {
        //given
        String message = "someString";
        for (int i = 0; i < 100; i++) {
            message += "someStringsomeStringsomeStringsomeString";
        }

        //when / then
        mockMvc.perform(post("/api/v1/supports/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(message)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAllTickets_admin_ok_and_user_forbidden() throws Exception {
        //given
        Page<TicketDto> page = new PageImpl<>(List.of(mock(TicketDto.class)));
        when(ticketService.findAllTickets(any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/supports/tickets")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId).
                                claim("roles","ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        // when / then
        verify(ticketService).findAllTickets(any(Pageable.class));
        mockMvc.perform(get("/api/v1/supports/tickets")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)
                                .claim("roles","ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void findAllTicketsByUserId_admin_ok_and_user_forbidden() throws Exception {
        //given
        UUID targetUser = UUID.randomUUID();
        Page<TicketDto> page = new PageImpl<>(List.of(mock(TicketDto.class)));
        when(ticketService.findTicketsByUserId(eq(targetUser), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/supports/tickets/{userId}", targetUser)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)
                                .claim("roles","ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        //when / then
        verify(ticketService).findTicketsByUserId(eq(targetUser), any(Pageable.class));
        mockMvc.perform(get("/api/v1/supports/tickets/{userId}", targetUser)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId).claim("roles", "ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void findMyTickets_returnDtos() throws Exception {
        //given
        Page<TicketDto> page = new PageImpl<>(List.of(mock(TicketDto.class)));
        when(ticketService.findMyTickets(eq(userId), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/supports/tickets/me")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(ticketService).findMyTickets(eq(userId), any(Pageable.class));
    }

    @Test
    void findMyInProgressTickets_admin_ok_and_user_forbidden() throws Exception {
        //given
        Page<TicketDto> page = new PageImpl<>(List.of(mock(TicketDto.class)));
        when(ticketService.findInProgressTickets(eq(userId), any(Pageable.class)))
                .thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/supports/tickets/in-progress/me")
                        .with(jwt().jwt(jwt -> jwt.claim("sub",  userId)
                                .claim("roles", "ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(ticketService).findInProgressTickets(eq(userId), any(Pageable.class));

        //when / thne
        mockMvc.perform(get("/api/v1/supports/tickets/in-progress/me")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)
                                .claim("roles", "ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void findTicketsWithOpenStatus_admin_ok_and_user_forbidden() throws Exception {
        //given
        Page<TicketDto> page = new PageImpl<>(List.of(mock(TicketDto.class)));
        when(ticketService.findAllOpenTickets(any(Pageable.class))).thenReturn(page);
        //when / then
        mockMvc.perform(get("/api/v1/supports/tickets/open")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)
                                .claim("roles", "ROLE_ADMIN"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(ticketService).findAllOpenTickets(any(Pageable.class));

        //when / then
        mockMvc.perform(get("/api/v1/supports/tickets/open")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId)
                                .claim("roles", "ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void takeAndCloseTicket_closed() throws Exception {
        //given
        TicketDto dto = new TicketDto(
                ticketId,
                userId,
                assignedTicketId,
                "i need a help",
                TicketStatus.OPEN,
                Instant.now(),
                Instant.now(),
                null
        );
        when(ticketService.takeTicket(eq(userId), eq(ticketId))).thenReturn(dto);
        when(ticketService.closeTicket(eq(userId), eq(ticketId))).thenReturn(dto);

        //when / then
        mockMvc.perform(post("/api/v1/supports/tickets/take/{ticketId}", ticketId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(ticketService).takeTicket(eq(userId), eq(ticketId));

        //when / then
        mockMvc.perform(post("/api/v1/supports/tickets/close/{ticketId}", ticketId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(ticketService).closeTicket(eq(userId), eq(ticketId));
    }

    @Test
    void sendMessage_valid_ok_and_bindingErrorScenarios() throws Exception {
        //given
        SendingMessage sending = new SendingMessage(
                "someString"
        );
        MessageDto messageDto = new MessageDto(
                messageId,
                ticketId,
                userId,
                Role.USER,
                "someString",
                Instant.now()
        );
        when(messageService.sendMessage(eq(ticketId), eq(userId), any(SendingMessage.class), eq(false)))
                .thenReturn(messageDto);

        //when / then
        mockMvc.perform(post("/api/v1/supports/tickets/{ticketId}/messages/send", ticketId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sending))
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isOk());
        verify(messageService).sendMessage(eq(ticketId), eq(userId), any(SendingMessage.class), eq(false));

        String message = "someString";
        for (int i = 0; i < 100; i++) {
            message += "someStringsomeStringsomeStringsomeString";
        }
        SendingMessage bedSend = new SendingMessage(
                message
        );
        mockMvc.perform(post("/api/v1/supports/tickets/{ticketId}/messages/send", ticketId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bedSend))
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAllMessagesByTicket_ok() throws Exception {
        //given
        Page<MessageDto> page = new PageImpl<>(List.of(mock(MessageDto.class)));
        when(messageService.findAllMessagesByTicket(eq(ticketId), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/supports/tickets/{ticketId}/messages", ticketId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(messageService).findAllMessagesByTicket(eq(ticketId), any(Pageable.class));
    }
}