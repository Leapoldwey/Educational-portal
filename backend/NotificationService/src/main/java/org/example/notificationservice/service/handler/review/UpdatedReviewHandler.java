package org.example.notificationservice.service.handler.review;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.core.review.UpdatedReviewEvent;
import org.example.notificationservice.dto.StudentDto;
import org.example.notificationservice.dto.TutorDto;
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
import org.example.notificationservice.service.client.StudentClient;
import org.example.notificationservice.service.client.TutorClient;
import org.example.notificationservice.utils.TemplateRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UpdatedReviewHandler implements EventHandler<UpdatedReviewEvent> {
    private final TutorClient tutorClient;
    private final DynamicCounters counters;
    private final TemplateRenderer renderer;
    private final StudentClient studentClient;
    private final SanitizerService sanitizerService;
    private final NotificationTemplateRepository notificationTemplateRepository;

    @Value("${web.client.base-url.review}")
    private String baseReviewUrl;
    @Value("${handle.uri.review-by-id}")
    private String reviewUri;

    @Override
    public EventType eventType() {
        return EventType.REVIEW_UPDATED;
    }

    @Override
    public Class<UpdatedReviewEvent> eventClass() {
        return UpdatedReviewEvent.class;
    }

    @Override
    public List<Notification> handle(UpdatedReviewEvent event) {
        String code = "review-updated";
        NotificationTemplate template = notificationTemplateRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, code));

        String reviewUrl = baseReviewUrl + reviewUri;

        Optional<StudentDto> studentDto = studentClient.findByStudentId(event.studentId());
        String studentName = studentDto.map(StudentDto::displayName).orElse("студента");

        Optional<TutorDto> tutorDto = tutorClient.findByTutorId(event.tutorId());
        String tutorName = tutorDto.map(TutorDto::displayName).orElse("уважаемый преподаватель");
        UUID userId = tutorDto.map(TutorDto::userId).orElse(null);

        Map<String,Object> vars = Map.of(
                "tutorName", tutorName,
                "studentName", studentName,
                "oldRating", event.oldRating(),
                "rating", event.rating(),
                "reviewUrl", reviewUrl + event.reviewId()
        );

        Notification n = Notification.builder()
                .userId(userId)
                .title(getTitle(template.getSubjectTemplate(), vars))
                .body(getBody(template.getBodyTemplate(), vars))
                .metadata(Map.of(
                        "templateCode", template.getCode(),
                        "reviewId", event.reviewId().toString()))
                .sourceEventType(eventType().getCode())
                .sourceEventId(event.eventId())
                .build();

        counters.counter(
                        "notification.handler.processed_total",
                        Tags.of("event", eventType().getCode(), "result", "success"))
                .increment();

        return List.of(n);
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