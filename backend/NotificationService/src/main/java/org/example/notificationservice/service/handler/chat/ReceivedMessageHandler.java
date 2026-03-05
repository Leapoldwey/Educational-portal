package org.example.notificationservice.service.handler.chat;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.core.chat.SentMessageEvent;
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

import java.util.*;

@Component
@RequiredArgsConstructor
public class ReceivedMessageHandler implements EventHandler<SentMessageEvent> {
    private final DynamicCounters counters;
    private final TemplateRenderer renderer;
    private final SanitizerService sanitizerService;
    private final NotificationTemplateRepository notificationTemplateRepository;

    @Value("${handle.uri.messages}")
    private String messagesUri;
    @Value("${web.client.base-url.frontend}")
    private String baseChatUrl;

    @Override
    public EventType eventType() {
        return EventType.MESSAGE_RECEIVED;
    }

    @Override
    public Class<SentMessageEvent> eventClass() {
        return SentMessageEvent.class;
    }

    @Override
    public List<Notification> handle(SentMessageEvent event) {
        String code = "message-received";
        NotificationTemplate template = notificationTemplateRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, code));

        String messageUrl = baseChatUrl + messagesUri + "/" + event.messageId();

        Map<String,Object> vars = Map.of(
                "senderDisplayName", Optional.ofNullable(event.senderDisplayName()).orElse("пользователь"),
                "conversationUrl", messageUrl
        );

        List<UUID> participants = event.participants();
        List<Notification> result = new ArrayList<>();

        for (UUID participant : participants) {
            if (participant.equals(event.fromUserId())) {
                continue;
            }

            Notification notification = Notification.builder()
                    .userId(participant)
                    .title(getTitle(template.getSubjectTemplate(), vars))
                    .body(getBody(template.getBodyTemplate(), vars))
                    .metadata(Map.of(
                            "templateCode", template.getCode(),
                            "messageId", event.messageId().toString(),
                            "senderId", event.fromUserId().toString()
                    ))
                    .sourceEventType(eventType().getCode())
                    .sourceEventId(event.id())
                    .build();

            result.add(notification);
        }

        counters.counter(
                        "notification.handler.processed_total",
                        Tags.of("event", eventType().getCode(), "result", "success"))
                .increment();

        return result;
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
