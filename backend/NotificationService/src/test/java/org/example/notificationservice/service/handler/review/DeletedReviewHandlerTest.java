package org.example.notificationservice.service.handler.review;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.core.review.DeletedReviewEvent;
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
import org.example.notificationservice.service.SanitizerService;
import org.example.notificationservice.service.client.StudentClient;
import org.example.notificationservice.service.client.TutorClient;
import org.example.notificationservice.utils.TemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeletedReviewHandlerTest {
    @Mock
    private TutorClient tutorClient;
    @Mock
    private StudentClient studentClient;
    @Mock
    private DynamicCounters counters;
    @Mock
    private TemplateRenderer renderer;
    @Mock
    private SanitizerService sanitizerService;
    @Mock
    private NotificationTemplateRepository templateRepository;
    @Mock
    private Counter counter;

    @InjectMocks
    private DeletedReviewHandler handler;

    private NotificationTemplate template;
    private DeletedReviewEvent event;
    private final String templateCode = "review-deleted";
    private final UUID eventId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();
    private final UUID tutorId = UUID.randomUUID();
    private final UUID reviewId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final String studentName = "Михаил";
    private final String tutorName = "Иван";
    private final Instant createdAt = Instant.now();

    @BeforeEach
    void setUp() {
        template = new NotificationTemplate();
        template.setId(UUID.randomUUID());
        template.setCode(templateCode);
        template.setSubjectTemplate("Review deleted from {{studentName}}");
        template.setBodyTemplate("<p>Review from {{createdAt}} was deleted</p>");
        event = new DeletedReviewEvent(
                eventId,
                reviewId,
                "type",
                tutorId,
                studentId,
                userId,
                5,
                createdAt
        );

        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    @Test
    void handle_shouldCreateNotificationForDeletedReview() {
        // given
        StudentDto studentDto = new StudentDto(
                studentId, studentName, "url", userId
        );
        TutorDto tutorDto = new TutorDto(
                tutorId, userId, tutorName
        );
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(studentClient.findByStudentId(studentId)).thenReturn(Optional.of(studentDto));
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.of(tutorDto));
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title", "Sanitized Body");

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);
        Notification notification = result.get(0);
        assertThat(notification.getUserId()).isEqualTo(userId);
        assertThat(notification.getTitle()).isEqualTo("Sanitized Title");
        assertThat(notification.getBody()).isEqualTo("Sanitized Body");
        assertThat(notification.getSourceEventType()).isEqualTo(EventType.REVIEW_DELETED.getCode());
        assertThat(notification.getSourceEventId()).isEqualTo(eventId);
        Map<String, String> metadata = notification.getMetadata();
        assertThat(metadata)
                .containsEntry("templateCode", templateCode)
                .containsEntry("reviewId", reviewId.toString());
        verify(renderer).render(eq(template.getSubjectTemplate()), argThat(vars ->
                tutorName.equals(vars.get("tutorName")) &&
                        studentName.equals(vars.get("studentName")) &&
                        createdAt.equals(vars.get("createdAt"))
        ));
        verify(renderer).render(eq(template.getBodyTemplate()), argThat(vars ->
                tutorName.equals(vars.get("tutorName")) &&
                        studentName.equals(vars.get("studentName")) &&
                        createdAt.equals(vars.get("createdAt"))
        ));
        verify(studentClient).findByStudentId(studentId);
        verify(tutorClient).findByTutorId(tutorId);
        verify(templateRepository).findByCode(templateCode);
        verify(renderer, times(2)).render(anyString(), anyMap());
        verify(sanitizerService, times(2)).sanitize(anyString(), any());
        verify(counters).counter("notification.handler.processed_total",
                Tags.of("event", EventType.REVIEW_DELETED.getCode(), "result", "success"));
        verify(counter).increment();
    }

    @Test
    void handle_shouldUseDefaultNamesWhenClientsReturnEmpty() {
        // given
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(studentClient.findByStudentId(studentId)).thenReturn(Optional.empty());
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.empty());
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title", "Sanitized Body");

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);
        Notification notification = result.get(0);
        assertThat(notification.getUserId()).isNull();
        verify(renderer).render(eq(template.getSubjectTemplate()), argThat(vars ->
                "уважаемый преподаватель".equals(vars.get("tutorName")) &&
                        "студента".equals(vars.get("studentName")) &&
                        createdAt.equals(vars.get("createdAt"))
        ));
    }

    @Test
    void handle_shouldThrowExceptionWhenTemplateNotFound() {
        // given
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.empty());

        // when/then
        assertThatThrownBy(() -> handler.handle(event))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND);

        verify(templateRepository).findByCode(templateCode);
        verifyNoInteractions(studentClient, tutorClient, renderer, sanitizerService, counters);
    }

    @Test
    void shouldReturnCorrectEventTypeAndClass() {
        assertThat(handler.eventType()).isEqualTo(EventType.REVIEW_DELETED);
        assertThat(handler.eventClass()).isEqualTo(DeletedReviewEvent.class);
    }

    @Test
    void shouldUseCorrectSanitizationContexts() {
        // given
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(studentClient.findByStudentId(studentId)).thenReturn(Optional.empty());
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.empty());
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized");

        // when
        handler.handle(event);

        // then
        verify(sanitizerService).sanitize(eq("Rendered Title"), eq(SanitizationContext.NOTIFICATION_TEXT));
        verify(sanitizerService).sanitize(eq("Rendered Body"), eq(SanitizationContext.NOTIFICATION_HTML));
    }
}