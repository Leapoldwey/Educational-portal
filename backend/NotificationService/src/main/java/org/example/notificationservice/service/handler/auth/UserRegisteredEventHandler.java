package org.example.notificationservice.service.handler.auth;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.auth.TokenRequestedEvent;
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
import org.example.notificationservice.utils.DecryptUrl;
import org.example.notificationservice.utils.TemplateRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserRegisteredEventHandler implements EventHandler<TokenRequestedEvent> {
    private final DecryptUrl decryptUrl;
    private final DynamicCounters counters;
    private final TemplateRenderer renderer;
    private final SanitizerService sanitizerService;
    private final NotificationTemplateRepository notificationTemplateRepository;

    @Value("${web.client.base-url.auth}")
    private String baseAuthUrl;
    @Value("${handle.uri.confirm}")
    private String confirmUri;

    @Override
    public EventType eventType() {
        return EventType.USER_REGISTERED;
    }

    @Override
    public Class<TokenRequestedEvent> eventClass() {
        return TokenRequestedEvent.class;
    }

    @Override
    public List<Notification> handle(TokenRequestedEvent event) {
        String code = "user-registered";
        NotificationTemplate template = notificationTemplateRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, code));

        String confirmationUrl = decryptUrl.getDecryptedUrl(event, baseAuthUrl, confirmUri);

        Map<String, Object> vars = Map.of(
                "email", event.email(),
                "confirmationUrl", confirmationUrl,
                "expiresAt", event.expiresAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
        );

        Notification notification = Notification.builder()
                .userId(null)
                .title(getTitle(template.getSubjectTemplate(), vars))
                .body(getBody(template.getBodyTemplate(), vars))
                .metadata(Map.of("templateCode", template.getCode()))
                .sourceEventType(eventType().getCode())
                .sourceEventId(event.eventId())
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
