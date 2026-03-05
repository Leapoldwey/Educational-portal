package org.example.notificationservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.notificationPreference.EnabledChannelDto;
import org.example.notificationservice.dto.notificationPreference.NotificationPreferenceDto;
import org.example.notificationservice.dto.notificationPreference.UpdatedNotificationPreference;
import org.example.notificationservice.dto.notificationPreference.UpdatingNotificationPreference;
import org.example.notificationservice.service.NotificationPreferenceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notification-preferences")
@Tag(name = "Настройки уведомлений", description = "Предпочтения пользователя")
public class NotificationPreferenceController {
    private final NotificationPreferenceService notificationPreferenceService;

    @PutMapping("/editing")
    public ResponseEntity<UpdatedNotificationPreference> update(@AuthenticationPrincipal Jwt jwt,
                                                                @RequestBody
                                                                UpdatingNotificationPreference notificationPreference) {
        return new ResponseEntity<>(notificationPreferenceService.update(
                UUID.fromString(jwt.getSubject()),
                notificationPreference),
                HttpStatus.OK
        );
    }

    @GetMapping("/viewing")
    public ResponseEntity<NotificationPreferenceDto> findByUser(@AuthenticationPrincipal Jwt jwt) {
        return new ResponseEntity<>(notificationPreferenceService.findByUserId(
                UUID.fromString(jwt.getSubject())),
                HttpStatus.OK
        );
    }

    @GetMapping("/channels")
    public ResponseEntity<List<EnabledChannelDto>> findEnabledChannels(@AuthenticationPrincipal Jwt jwt) {
        return new ResponseEntity<>(notificationPreferenceService.findEnabledChannels(
                UUID.fromString(jwt.getSubject())),
                HttpStatus.OK
        );
    }
}









