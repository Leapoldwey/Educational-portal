package org.example.notificationservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.notificationservice.dto.notificationTemplate.*;
import org.example.notificationservice.service.NotificationTemplateService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notification-templates")
@Tag(name = "Шаблоны уведомлений", description = "CRUD шаблонов")
public class NotificationTemplateController {
    private final NotificationTemplateService notificationTemplateService;

    @PostMapping()
    public ResponseEntity<CreatedNotificationTemplate> save(@RequestBody
                                                                CreatingNotificationTemplate notificationTemplate) {
        return new ResponseEntity<>(notificationTemplateService.save(notificationTemplate), HttpStatus.CREATED);
    }

    @PutMapping("/{notificationTemplateId}")
    public ResponseEntity<UpdatedNotificationTemplate> update(@PathVariable("notificationTemplateId")
                                                                  UUID notificationTemplateId,
                                                              UpdatingNotificationTemplate updatingNotificationTemplate) {
        return new ResponseEntity<>(notificationTemplateService.update(
                notificationTemplateId,
                updatingNotificationTemplate),
                HttpStatus.OK
        );
    }

    @GetMapping("/{notificationTemplateId}")
    public ResponseEntity<NotificationTemplateDto> findById(@PathVariable("notificationTemplateId")
                                                                UUID notificationTemplateId) {
        return new ResponseEntity<>(notificationTemplateService.findById(notificationTemplateId), HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<Page<NotificationTemplateDto>> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return new ResponseEntity<>(notificationTemplateService.findAll(pageable), HttpStatus.OK);
    }

    @DeleteMapping("/{notificationTemplateId}")
    public ResponseEntity<Void> deleteById(@PathVariable("notificationTemplateId") UUID notificationTemplateId) {
        notificationTemplateService.deleteById(notificationTemplateId);

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}















