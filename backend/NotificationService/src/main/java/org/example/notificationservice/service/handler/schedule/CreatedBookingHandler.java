package org.example.notificationservice.service.handler.schedule;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.core.schedule.CreatedBookingEvent;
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

import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
@RequiredArgsConstructor
public class CreatedBookingHandler implements EventHandler<CreatedBookingEvent> {
    private final TutorClient tutorClient;
    private final DynamicCounters counters;
    private final TemplateRenderer renderer;
    private final StudentClient studentClient;
    private final SanitizerService sanitizerService;
    private final NotificationTemplateRepository notificationTemplateRepository;

    @Value("${handle.uri.bookings}")
    private String bookingsUri;
    @Value("${web.client.base-url.schedule}")
    private String baseScheduleUrl;

    @Override
    public EventType eventType() {
        return EventType.BOOKING_CREATED;
    }

    @Override
    public Class<CreatedBookingEvent> eventClass() {
        return CreatedBookingEvent.class;
    }

    @Override
    public List<Notification> handle(CreatedBookingEvent event) {
        String codeForStudent = "booking-created";
        String codeForTutor = "booking-created-tutor";

        NotificationTemplate studentTemplate = notificationTemplateRepository.findByCode(codeForStudent)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, codeForStudent));
        NotificationTemplate tutorTemplate = notificationTemplateRepository.findByCode(codeForTutor)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND, codeForTutor));

        String bookingUrl = baseScheduleUrl + bookingsUri + "/" + event.bookingId();

        Optional<StudentDto> studentDto = studentClient.findByStudentId(event.studentId());
        String studentName = studentDto.map(StudentDto::displayName).orElse("уважаемый студент");
        UUID studentId = studentDto.map(StudentDto::userId).orElse(null);

        Optional<TutorDto> tutorDto = tutorClient.findByTutorId(event.tutorId());
        String tutorName = tutorDto.map(TutorDto::displayName).orElse("");
        UUID tutorId = tutorDto.map(TutorDto::userId).orElse(null);

        Map<String,Object> vars = Map.of(
                "studentName", studentName,
                "tutorName", tutorName,
                "startTime", event.startTime().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                "bookingUrl", bookingUrl
        );

        List<Notification> notifications = new ArrayList<>(2);
        notifications.add(buildNotification(studentId, studentTemplate, vars, studentName, tutorName, event));
        notifications.add(buildNotification(tutorId, tutorTemplate, vars, studentName, tutorName, event));

        counters.counter(
                        "notification.handler.processed_total",
                        Tags.of("event", eventType().getCode(), "result", "success"))
                .increment();

        return notifications;
    }

    private Notification buildNotification(UUID userId,
                                           NotificationTemplate template,
                                           Map<String,Object> vars,
                                           String studentName,
                                           String tutorName,
                                           CreatedBookingEvent event) {
        return Notification.builder()
                .userId(userId)
                .title(getTitle(template.getSubjectTemplate(), vars))
                .body(getBody(template.getBodyTemplate(), vars))
                .metadata(Map.of(
                        "templateCode", template.getCode(),
                        "studentName", studentName,
                        "tutorName", tutorName))
                .sourceEventType(eventType().getCode())
                .sourceEventId(event.id())
                .build();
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
