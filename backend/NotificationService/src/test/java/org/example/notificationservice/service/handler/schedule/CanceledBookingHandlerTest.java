package org.example.notificationservice.service.handler.schedule;

import io.micrometer.core.instrument.Counter;
import org.example.core.schedule.CanceledBookingEvent;
import org.example.notificationservice.dto.StudentDto;
import org.example.notificationservice.dto.TutorDto;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.enums.EventType;
import org.example.notificationservice.exception.BusinessException;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CanceledBookingHandlerTest {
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
    private CanceledBookingHandler handler;

    private NotificationTemplate template;
    private CanceledBookingEvent event;
    private UUID studentId = UUID.randomUUID();
    private UUID userId = UUID.randomUUID();
    private UUID tutorId = UUID.randomUUID();
    private UUID eventId = UUID.randomUUID();
    private UUID bookingId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(handler, "bookingsUri", "/bookings");
        ReflectionTestUtils.setField(handler, "baseScheduleUrl", "http://front");
        template = new NotificationTemplate();
        template.setCode("booking-canceled");
        template.setSubjectTemplate("Canceled {{studentName}}");
        template.setBodyTemplate("Body");
        event = new CanceledBookingEvent(eventId, tutorId, studentId, bookingId, LocalDateTime.now());
        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    @Test
    void handle_success() {
        //given
        willReturn(Optional.of(template))
                .given(templateRepository).findByCode("booking-canceled");
        willReturn(Optional.of(new StudentDto(studentId, "Student", "url", userId)))
                .given(studentClient).findByStudentId(any(UUID.class));
        willReturn(Optional.of(new TutorDto(tutorId, userId, "Tutor")))
                .given(tutorClient).findByTutorId(any(UUID.class));
        willReturn("Rendered Title", "Rendered Body")
                .given(renderer).render(anyString(), anyMap());
        willReturn("Sanitized Title", "Sanitized Body")
                .given(sanitizerService).sanitize(anyString(), any());

        //when
        List<Notification> result = handler.handle(event);

        //then
        assertThat(result).hasSize(1);
        Notification n = result.get(0);
        assertThat(n.getTitle()).isEqualTo("Sanitized Title");
        assertThat(n.getBody()).isEqualTo("Sanitized Body");
        assertThat(n.getSourceEventId()).isEqualTo(eventId);
        verify(counter).increment();
    }

    @Test
    void handle_templateNotFound() {
        //given
        when(templateRepository.findByCode(anyString())).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> handler.handle(event))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void eventTypeAndClass() {
        //when / then
        assertThat(handler.eventType()).isEqualTo(EventType.BOOKING_CANCELED);
        assertThat(handler.eventClass()).isEqualTo(CanceledBookingEvent.class);
    }
}