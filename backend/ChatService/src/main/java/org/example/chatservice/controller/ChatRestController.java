package org.example.chatservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chatservice.dto.conversation.*;
import org.example.chatservice.dto.message.MessageDto;
import org.example.chatservice.dto.message.MessageEditing;
import org.example.chatservice.dto.participant.AddParticipantRequest;
import org.example.chatservice.dto.participant.ParticipantDto;
import org.example.chatservice.dto.participant.RoleChangeDto;
import org.example.chatservice.enums.ConversationType;
import org.example.chatservice.enums.ParticipantRole;
import org.example.chatservice.service.ConversationService;
import org.example.chatservice.service.MessageService;
import org.example.chatservice.service.ParticipantService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/chats")
@Tag(name = "Чаты", description = "Беседы, сообщения, участники")
public class ChatRestController {
    private final MessageService messageService;
    private final ParticipantService participantService;
    private final ConversationService conversationService;

    @PostMapping
    public ResponseEntity<ConversationDto> createConversation(@AuthenticationPrincipal Jwt jwt,
                                                              @Valid
                                                              @RequestBody CreateConversationRequest req,
                                                              BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        ConversationDto conv = conversationService
                .createConversation(
                        UUID.fromString(jwt.getSubject()),
                        new HashSet<>(req.participantIds()),
                        ConversationType.valueOf(req.type()),
                        req.title(),
                        req.snapshots()
                );
        return ResponseEntity.status(HttpStatus.CREATED).body(conv);
    }

    @GetMapping()
    public ResponseEntity<Page<ConversationDtos>> findAllConversationsByUserId(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(conversationService.findAllConversationsByUserId(
                UUID.fromString(jwt.getSubject()), pageable),
                HttpStatus.OK
        );
    }

    @GetMapping("/{conversationId}")
    public ResponseEntity<ConversationDto> findConversationById(@AuthenticationPrincipal Jwt jwt,
                                                                @PathVariable("conversationId") UUID conversationId) {
        return new ResponseEntity<>(conversationService.findConversationById(
                conversationId,
                UUID.fromString(jwt.getSubject())),
                HttpStatus.OK
        );
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ConversationDtos>> findConversationByTitle(
            @AuthenticationPrincipal Jwt jwt, @RequestParam("title")String title,
            @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(
                conversationService.findConversationByTitle(
                        UUID.fromString(jwt.getSubject()),
                        title,
                        pageable
                ),
                HttpStatus.OK
        );
    }

    @PatchMapping("/{conversationId}/rename")
    public RenamedConversationDto renameConversation(@AuthenticationPrincipal Jwt jwt,
                                                     @PathVariable("conversationId") UUID conversationId,
                                                     @Valid @RequestBody RenameConversationDto dto,
                                                     BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return ResponseEntity.ok(
                conversationService.renameConversation(
                        conversationId,
                        UUID.fromString(jwt.getSubject()),
                        dto.newTitle())).getBody();

    }

    @DeleteMapping("/{conversationId}/me")
    public ResponseEntity<Void> deleteConversationById(@AuthenticationPrincipal Jwt jwt,
                                                       @PathVariable("conversationId") UUID conversationId) {
        conversationService.deleteConversationForUser(conversationId, UUID.fromString(jwt.getSubject()));

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @DeleteMapping("/{conversationId}/all")
    public ResponseEntity<Void> deleteConversationForAll(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable("conversationId") UUID conversationId) {
        conversationService.deleteConversationForAll(
                conversationId,
                UUID.fromString(jwt.getSubject())
        );

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @PatchMapping("/{conversationId}/messages/{messageId}")
    public ResponseEntity<MessageDto> editMessageById(@AuthenticationPrincipal Jwt jwt,
                                                      @PathVariable("conversationId") UUID conversationId,
                                                      @PathVariable("messageId") UUID messageId,
                                                      @Valid
                                                      @RequestBody MessageEditing messageEditing,
                                                      BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(messageService.editMessage(
                conversationId,
                messageId,
                UUID.fromString(jwt.getSubject()),
                messageEditing.messageText()),
                HttpStatus.OK);
    }

    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<Page<MessageDto>> findMessagesByConversationIdAndDate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId,
            @RequestParam(value = "before", required = false) String beforeIso,
            @PageableDefault(size = 50, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Instant before = beforeIso == null ? null : Instant.parse(beforeIso);

        return ResponseEntity.ok(messageService.findMessagesByConversationIdAndDate(
                conversationId,
                UUID.fromString(jwt.getSubject()),
                before,
                pageable)
        );
    }

    @GetMapping("/messages/{id}")
    public ResponseEntity<MessageDto> findMessageById(@AuthenticationPrincipal Jwt jwt,
                                                      @PathVariable("id") UUID id) {
        return new ResponseEntity<>(messageService.findMessageById(
                id,
                UUID.fromString(jwt.getSubject())),
                HttpStatus.OK
        );
    }

    @GetMapping("/{conversationId}/messages/search")
    public ResponseEntity<Page<MessageDto>> findMessagesByConversationIdAndText(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("conversationId") UUID conversationId,
            @RequestParam("text") String text,
            @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(messageService.findMessageByText(
                UUID.fromString(jwt.getSubject()),
                conversationId,
                text,
                pageable),
                HttpStatus.OK
        );
    }

    @PostMapping("/{conversationId}/participants")
    public ResponseEntity<List<ParticipantDto>> addParticipant(@AuthenticationPrincipal Jwt jwt,
                                                               @PathVariable("conversationId") UUID conversationId,
                                                               @RequestBody AddParticipantRequest request) {
        return new ResponseEntity<>(participantService.addParticipant(
                conversationId,
                UUID.fromString(jwt.getSubject()),
                request),
                HttpStatus.CREATED
        );
    }

    @PatchMapping("/{conversationId}/participants/{participantId}")
    public ResponseEntity<Void> changeParticipantRole(@AuthenticationPrincipal Jwt jwt,
                                                      @PathVariable("conversationId") UUID conversationId,
                                                      @PathVariable("participantId")  UUID participantId,
                                                      @Valid @RequestBody RoleChangeDto request,
                                                      BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        participantService.changeParticipantRole(
                conversationId,
                UUID.fromString(jwt.getSubject()),
                participantId,
                ParticipantRole.valueOf(request.role().toUpperCase())
        );

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{conversationId}/participants/{participantId}")
    public ResponseEntity<Void> removeParticipant(@AuthenticationPrincipal Jwt jwt,
                                                  @PathVariable("conversationId") UUID conversationId,
                                                  @PathVariable("participantId") UUID participantId) {
        participantService.removeParticipant(
                conversationId,
                UUID.fromString(jwt.getSubject()),
                participantId
        );

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{conversationId}/messages/{messageId}")
    public ResponseEntity<Void> deleteMessage(@AuthenticationPrincipal Jwt jwt,
                                              @PathVariable("conversationId") UUID conversationId,
                                              @PathVariable("messageId") UUID messageId) {
        messageService.deleteMessageForEveryone(conversationId, messageId, UUID.fromString(jwt.getSubject()));

        return ResponseEntity.noContent().build();
    }
}











