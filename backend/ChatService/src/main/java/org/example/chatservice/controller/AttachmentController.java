package org.example.chatservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.chatservice.dto.attachment.AttachmentInitRequest;
import org.example.chatservice.dto.attachment.AttachmentCompleteRequest;
import org.example.chatservice.dto.attachment.AttachmentCompleteResponse;
import org.example.chatservice.dto.attachment.AttachmentInitResponse;
import org.example.chatservice.service.AttachmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/chats/{conversationId}/attachments")
@Tag(name = "Вложения чата", description = "Загрузка файлов в чат")
public class AttachmentController {
    private final AttachmentService attachmentService;

    @PostMapping("/init")
    public ResponseEntity<AttachmentInitResponse> init(@AuthenticationPrincipal Jwt jwt,
                                                       @PathVariable("conversationId") UUID conversationId,
                                                       @Valid @RequestBody AttachmentInitRequest request,
                                                       BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(attachmentService.initFile(
                UUID.fromString(jwt.getSubject()),
                conversationId,
                request),
                HttpStatus.CREATED
        );
    }

    @PostMapping("/complete")
    public ResponseEntity<AttachmentCompleteResponse> complete(@AuthenticationPrincipal Jwt jwt,
                                                               @Valid @RequestBody AttachmentCompleteRequest req,
                                                               BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(attachmentService.completeInitFile(
                UUID.fromString(jwt.getSubject()),
                req),
                HttpStatus.CREATED
        );
    }
}
