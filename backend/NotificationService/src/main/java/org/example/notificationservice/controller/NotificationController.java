package org.example.notificationservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.notification.NotificationDto;
import org.example.notificationservice.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notifications")
@Tag(name = "Уведомления", description = "Список и прочтение уведомлений")
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<Page<NotificationDto>> findAllByUser(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(notificationService.findAllByUserId(
                UUID.fromString(jwt.getSubject()),
                pageable),
                HttpStatus.OK
        );
    }

    @GetMapping("/{notificationId}")
    public ResponseEntity<NotificationDto> findById(@AuthenticationPrincipal Jwt jwt,
                                                    @PathVariable UUID notificationId) {
        return new ResponseEntity<>(notificationService.findById(
                UUID.fromString(jwt.getSubject()),
                notificationId),
                HttpStatus.OK
        );
    }

    @PostMapping("/{notificationId}/read")
    public ResponseEntity<Void> readNotification(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable UUID notificationId) {
        notificationService.readNotification(UUID.fromString(jwt.getSubject()), notificationId);

        return new ResponseEntity<>(HttpStatus.OK);
    }
}
