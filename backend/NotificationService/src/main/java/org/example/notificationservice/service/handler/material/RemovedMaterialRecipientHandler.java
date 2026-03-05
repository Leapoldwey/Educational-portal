package org.example.notificationservice.service.handler.material;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.core.material.RemovedParticipantEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.enums.EventType;
import org.example.notificationservice.enums.SanitizationContext;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationTemplateRepository;
import org.example.notificationservice.service.EventHandler;
import org.example.notificationservice.service.SanitizerService;
import org.example.notificationservice.utils.TemplateRenderer;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RemovedMaterialRecipientHandler implements EventHandler<RemovedParticipantEvent> {
    private final DynamicCounters counters;
    private final TemplateRenderer renderer;
    private final SanitizerService sanitizerService;
    private final NotificationTemplateRepository notificationTemplateRepository;

    @Override
    public EventType eventType() {
        return EventType.MATERIAL_PARTICIPANT_REMOVED;
    }

    @Override
    public Class<RemovedParticipantEvent> eventClass() {
        return RemovedParticipantEvent.class;
    }

    @Override
    public List<Notification> handle(RemovedParticipantEvent event) {
        String code = "material-removed";
        NotificationTemplate template = notificationTemplateRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, code));

        String materialUrl = "";

        Map<String, Object> vars = Map.of(
                "title", Optional.ofNullable(event.title()).orElse(""),
                "removedAt", event.removedAt(),
                "supportUrl", materialUrl
        );

        Notification notification = Notification.builder()
                .userId(event.studentId())
                .title(getTitle(template.getSubjectTemplate(), vars))
                .body(getBody(template.getBodyTemplate(), vars))
                .metadata(Map.of(
                        "templateCode", template.getCode(),
                        "title", Optional.ofNullable(event.title()).orElse(""),
                        "senderId", event.tutorId().toString()
                ))
                .sourceEventType(eventType().getCode())
                .sourceEventId(event.id())
                .build();

        counters.counter(
                        "notification.handler.processed_total",
                        Tags.of("event", eventType().getCode(), "result", "success"))
                .increment();

        return List.of(notification);
    }

    private String getTitle(String subject, Map<String, Object> vars) {
        String title = renderer.render(subject, vars);
        return sanitizerService.sanitize(title, SanitizationContext.NOTIFICATION_TEXT);
    }

    private String getBody(String body, Map<String, Object> vars) {
        String htmlBody = renderer.render(body, vars);
        return sanitizerService.sanitize(htmlBody, SanitizationContext.NOTIFICATION_HTML);
    }
}
