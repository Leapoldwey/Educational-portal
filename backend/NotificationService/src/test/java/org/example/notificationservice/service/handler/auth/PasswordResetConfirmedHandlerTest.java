package org.example.notificationservice.service.handler.auth;

import io.micrometer.core.instrument.Counter;
import org.example.core.auth.ConfirmedPasswordResetEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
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

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetConfirmedHandlerTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private TemplateRenderer renderer;
    @Mock
    private SanitizerService sanitizerService;
    @Mock
    private NotificationTemplateRepository templateRepository;

    @InjectMocks
    private PasswordResetConfirmedHandler handler;

    @BeforeEach
    void setup() {
        counters = mock(DynamicCounters.class);
        renderer = mock(TemplateRenderer.class);
        sanitizerService = mock(SanitizerService.class);
        templateRepository = mock(NotificationTemplateRepository.class);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counterMock);

        handler = new PasswordResetConfirmedHandler(counters, renderer, sanitizerService, templateRepository);
    }

    @Test
    void handle_shouldReturnNotification() {
        //given
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(),
                "password-reset",
                "password",
                "passwprdreset",
                "Reset subject {{email}}",
                "Reset body {{enabledAt}}",
                Instant.now(),
                Instant.now()
        );
        when(templateRepository.findByCode("password-reset")).thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap())).thenReturn("rendered");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("sanitized");
        UUID userId = UUID.randomUUID();
        ConfirmedPasswordResetEvent event = new ConfirmedPasswordResetEvent(
                UUID.randomUUID(),
                userId,
                "test@mail.ru",
                LocalDateTime.now()
        );

        //when
        List<Notification> notifications = handler.handle(event);

        //then
        assertThat(notifications).hasSize(1);
        Notification notification = notifications.get(0);
        assertThat(notification.getUserId()).isEqualTo(userId);
        assertThat(notification.getTitle()).isEqualTo("sanitized");
        assertThat(notification.getBody()).isEqualTo("sanitized");
        assertThat(notification.getMetadata()).containsEntry("templateCode", "password-reset");
        assertThat(notification.getSourceEventType()).isEqualTo(handler.eventType().getCode());
        verify(counters).counter(eq("notification.handler.processed_total"), any());
    }
}