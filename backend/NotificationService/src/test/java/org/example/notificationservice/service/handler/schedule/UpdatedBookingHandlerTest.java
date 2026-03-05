package org.example.notificationservice.service.handler.schedule;

import io.micrometer.core.instrument.Counter;
import org.example.core.schedule.UpdatedBookingEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.enums.EventType;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UpdatedBookingHandlerTest {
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
    @Mock
    private UpdatedBookingEvent event;

    @InjectMocks
    private UpdatedBookingHandler handler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(handler, "bookingsUri", "/bookings");
        ReflectionTestUtils.setField(handler, "baseScheduleUrl", "http://schedule");
        event = new UpdatedBookingEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        NotificationTemplate template = new NotificationTemplate();
        template.setCode("booking-updated");
        template.setSubjectTemplate("Subj");
        template.setBodyTemplate("Body");
        lenient().when(templateRepository.findByCode("booking-updated"))
                .thenReturn(Optional.of(template));
        lenient().when(renderer.render(anyString(), anyMap()))
                .thenReturn("T", "B");
        lenient().when(sanitizerService.sanitize(anyString(), any()))
                .thenReturn("ST", "SB");
        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    @Test
    void handle_success() {
        //when
        List<Notification> result = handler.handle(event);

        // thwn
        assertThat(result).hasSize(1);
        verify(counter).increment();
    }

    @Test
    void eventTypeAndClass() {
        //when / then
        assertThat(handler.eventType()).isEqualTo(EventType.BOOKING_UPDATED);
        assertThat(handler.eventClass()).isEqualTo(UpdatedBookingEvent.class);
    }
}