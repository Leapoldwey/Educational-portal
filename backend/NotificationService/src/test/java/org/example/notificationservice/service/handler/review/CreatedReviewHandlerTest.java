package org.example.notificationservice.service.handler.review;

import io.micrometer.core.instrument.Counter;
import org.example.core.review.CreatedReviewEvent;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreatedReviewHandlerTest {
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
    private CreatedReviewHandler handler;

    private NotificationTemplate template;
    private CreatedReviewEvent event;
    private final String templateCode = "review-created";
    private final UUID eventId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();
    private final UUID tutorId = UUID.randomUUID();
    private final UUID reviewId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final Integer rating = 5;
    private final String studentName = "Иван";
    private final String tutorName = "Мария";
    private final Instant createdAt = Instant.now();

    @BeforeEach
    void setUp() throws Exception {
        template = new NotificationTemplate();
        template.setId(UUID.randomUUID());
        template.setCode(templateCode);
        template.setSubjectTemplate("New review from {{studentName}}");
        template.setBodyTemplate("<p>Rating: {{rating}}</p>");

        event = new CreatedReviewEvent(
                eventId,
                reviewId,
                "type",
                tutorId,
                studentId,
                userId,
                rating,
                createdAt
        );

        // Set properties via reflection
        setField(handler, "baseReviewUrl", "https://example.com");
        setField(handler, "reviewUri", "/reviews");

        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    private void setField(Object target, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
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
        assertThat(handler.eventType()).isEqualTo(EventType.REVIEW_CREATED);
        assertThat(handler.eventClass()).isEqualTo(CreatedReviewEvent.class);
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