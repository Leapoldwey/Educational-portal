package org.example.supportservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.supportservice.dto.message.MessageDto;
import org.example.supportservice.dto.message.SendingMessage;
import org.example.supportservice.dto.ticket.CreatedTicket;
import org.example.supportservice.dto.ticket.CreatingTicket;
import org.example.supportservice.dto.ticket.TicketDto;
import org.example.supportservice.service.MessageService;
import org.example.supportservice.service.TicketService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/supports")
@Tag(name = "Поддержка", description = "Тикеты и сообщения в поддержку")
public class SupportController {
    private final TicketService ticketService;
    private final MessageService messageService;

    @PostMapping("/tickets")
    public ResponseEntity<CreatedTicket> createTicket(@AuthenticationPrincipal Jwt jwt,
                                                      @Valid
                                                      @RequestBody CreatingTicket creatingTicket,
                                                      BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(ticketService.createTicket(
                UUID.fromString(jwt.getSubject()),
                creatingTicket),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/tickets")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<TicketDto>> findAllTickets(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ticketService.findAllTickets(pageable));
    }

    @GetMapping("/tickets/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<TicketDto>> findAllTicketsByUserId(
            @PathVariable UUID userId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ticketService.findTicketsByUserId(userId, pageable));
    }

    @GetMapping("/tickets/me")
    public ResponseEntity<Page<TicketDto>> findMyTickets(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ticketService.findMyTickets(UUID.fromString(jwt.getSubject()), pageable));
    }

    @GetMapping("/tickets/in-progress/me")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<TicketDto>> findMyInProgressTickets(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ticketService.findInProgressTickets(UUID.fromString(jwt.getSubject()), pageable));
    }


    @GetMapping("/tickets/open")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<TicketDto>> findTicketsWithOpenStatus(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ticketService.findAllOpenTickets(pageable));
    }

    @PostMapping("/tickets/take/{ticketId}")
    public ResponseEntity<TicketDto> takeTicket(@AuthenticationPrincipal Jwt jwt,
                                                @PathVariable("ticketId") UUID ticketId) {
        return ResponseEntity.ok(ticketService.takeTicket(UUID.fromString(jwt.getSubject()), ticketId));
    }

    @PostMapping("/tickets/close/{ticketId}")
    public ResponseEntity<TicketDto> closeTicket(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable("ticketId") UUID ticketId) {
        return ResponseEntity.ok(ticketService.closeTicket(UUID.fromString(jwt.getSubject()), ticketId));
    }

    @PostMapping("/tickets/{ticketId}/messages/send")
    public ResponseEntity<MessageDto> sendMessage(@AuthenticationPrincipal Jwt jwt,
                                                  @PathVariable("ticketId") UUID ticketId,
                                                  @Valid
                                                  @RequestBody SendingMessage sendingMessage,
                                                  BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return ResponseEntity.ok(messageService.sendMessage(
                ticketId,
                UUID.fromString(jwt.getSubject()),
                sendingMessage,
                isAdmin(jwt)));
    }

    @GetMapping("/tickets/{ticketId}/messages")
    public ResponseEntity<Page<MessageDto>> findAllMessagesByTicket(
            @PathVariable("ticketId") UUID ticketId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(messageService.findAllMessagesByTicket(ticketId, pageable));
    }

    private boolean isAdmin(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            return false;
        }

        return roles.stream()
                .anyMatch(r -> r.equals("ROLE_ADMIN") || r.equals("ROLE_SUPERADMIN")
                );
    }
}






