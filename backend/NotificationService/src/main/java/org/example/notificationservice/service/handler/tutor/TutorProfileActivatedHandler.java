package org.example.notificationservice.service.handler.tutor;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.core.tutor.ActivatedTutorProfile;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class TutorProfileActivatedHandler implements EventHandler<ActivatedTutorProfile> {
    private final DynamicCounters counters;
    private final TemplateRenderer renderer;
    private final SanitizerService sanitizerService;
    private final NotificationTemplateRepository notificationTemplateRepository;

    @Value("${web.client.base-url.frontend}")
    private String baseTutorUrl;
    @Value("${handle.uri.tutor-profile}")
    private String profile;

    @Override
    public EventType eventType() {
        return EventType.TUTOR_PROFILE_ACTIVATED;
    }

    @Override
    public Class<ActivatedTutorProfile> eventClass() {
        return ActivatedTutorProfile.class;
    }

    @Override
    public List<Notification> handle(ActivatedTutorProfile event) {
        String code = "tutor-activated";
        NotificationTemplate template = notificationTemplateRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, code));

        String tutorDashboardUrl = baseTutorUrl + profile;

        Map<String,Object> vars = Map.of(
                "displayName", event.displayName(),
                "activatedAt", event.activatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                "tutorDashboardUrl", tutorDashboardUrl
        );

        Notification notification = Notification.builder()
                .userId(event.userId())
                .title(getTitle(template.getSubjectTemplate(), vars))
                .body(getBody(template.getBodyTemplate(), vars))
                .metadata(Map.of(
                        "templateCode", template.getCode(),
                        "activatedAt", event.activatedAt().toString()))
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