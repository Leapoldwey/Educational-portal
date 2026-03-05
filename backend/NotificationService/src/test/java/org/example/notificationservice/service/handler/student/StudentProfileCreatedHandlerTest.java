package org.example.notificationservice.service.handler.student;

import io.micrometer.core.instrument.Counter;
import org.example.core.student.CreateStudentProfileEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.enums.EventType;
import org.example.notificationservice.enums.SanitizationContext;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentProfileCreatedHandlerTest {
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
    @Mock
    private CreateStudentProfileEvent event;
    @Mock
    private NotificationTemplate template;

    @InjectMocks
    private StudentProfileCreatedHandler handler;

    private final UUID eventId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final LocalDateTime createdAt = LocalDateTime.now();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(handler, "baseStudentUrl", "http://frontend");
        ReflectionTestUtils.setField(handler, "profile", "/profile");
        template = new NotificationTemplate();
        template.setCode("student-created");
        template.setSubjectTemplate("Welcome {{displayName}}");
        template.setBodyTemplate("<p>Created</p>");

        event = new CreateStudentProfileEvent(
                eventId,
                studentId,
                userId,
                "Mihail",
                createdAt
        );
        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    @Test
    void handle_shouldCreateNotification() {
        //given
        when(templateRepository.findByCode("student-created"))
                .thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap()))
                .thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any()))
                .thenReturn("Sanitized Title", "Sanitized Body");

        // when
        List<Notification> result = handler.handle(event);

        //then
        assertThat(result).hasSize(1);
        Notification notification = result.get(0);
        assertThat(notification.getUserId()).isEqualTo(userId);
        assertThat(notification.getTitle()).isEqualTo("Sanitized Title");
        assertThat(notification.getBody()).isEqualTo("Sanitized Body");
        assertThat(notification.getSourceEventType())
                .isEqualTo(EventType.STUDENT_PROFILE_CREATED.getCode());
        assertThat(notification.getSourceEventId()).isEqualTo(eventId);
        verify(renderer, times(2)).render(anyString(), anyMap());
        verify(sanitizerService).sanitize("Rendered Title", SanitizationContext.NOTIFICATION_TEXT);
        verify(sanitizerService).sanitize("Rendered Body", SanitizationContext.NOTIFICATION_HTML);
        verify(counter).increment();
    }

    @Test
    void handle_shouldThrowIfTemplateNotFound() {
        //given
        when(templateRepository.findByCode("student-created"))
                .thenReturn(Optional.empty());

        //when / then
        assertThatThrownBy(() -> handler.handle(event))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode",
                        ErrorCode.NOTIFICATION_TEMPLATE_NOT_FOUND);
        verifyNoInteractions(renderer, sanitizerService, counters);
    }

    @Test
    void shouldReturnCorrectEventTypeAndClass() {
        //when / then
        assertThat(handler.eventType())
                .isEqualTo(EventType.STUDENT_PROFILE_CREATED);
        assertThat(handler.eventClass())
                .isEqualTo(CreateStudentProfileEvent.class);
    }
}