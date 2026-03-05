package org.example.notificationservice.service.handler.tutor;

import io.micrometer.core.instrument.Counter;
import org.example.core.tutor.CreatedTutorProfileEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.enums.EventType;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationTemplateRepository;
import org.example.notificationservice.service.SanitizerService;
import org.example.notificationservice.utils.TemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorProfileCreatedHandlerTest {

    @Mock private DynamicCounters counters;
    @Mock private TemplateRenderer renderer;
    @Mock private SanitizerService sanitizerService;
    @Mock private NotificationTemplateRepository templateRepository;
    @Mock private Counter counter;
    @Mock
    private CreatedTutorProfileEvent event;
    @Mock
    private NotificationTemplate template;

    @InjectMocks
    private TutorProfileCreatedHandler handler;

    private final UUID eventId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID tutorId = UUID.randomUUID();
    private final LocalDateTime createdAt = LocalDateTime.now();

    @BeforeEach
    void setUp() {
        template = new NotificationTemplate();
        template.setCode("tutor-created");
        template.setSubjectTemplate("Created {{displayName}}");
        template.setBodyTemplate("<p>Body</p>");

        event = new CreatedTutorProfileEvent(
                eventId,
                tutorId,
                userId,
                "TutorName",
                createdAt
        );
        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    @Test
    void handle_shouldCreateNotification() {
        //given
        when(templateRepository.findByCode("tutor-created"))
                .thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap()))
                .thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any()))
                .thenReturn("Sanitized Title", "Sanitized Body");

        //when
        List<Notification> result = handler.handle(event);

        //then
        assertThat(result).hasSize(1);
        Notification notification = result.get(0);
        assertThat(notification.getUserId()).isEqualTo(userId);
        assertThat(notification.getSourceEventType())
                .isEqualTo(EventType.TUTOR_PROFILE_CREATED.getCode());
        verify(counter).increment();
    }

    @Test
    void handle_shouldThrowIfTemplateNotFound() {
        //given
        when(templateRepository.findByCode("tutor-created"))
                .thenReturn(Optional.empty());

        //when / then
        assertThatThrownBy(() -> handler.handle(event))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldReturnCorrectEventTypeAndClass() {
        //when / then
        assertThat(handler.eventType())
                .isEqualTo(EventType.TUTOR_PROFILE_CREATED);
        assertThat(handler.eventClass())
                .isEqualTo(CreatedTutorProfileEvent.class);
    }
}