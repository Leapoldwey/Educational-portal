package org.example.notificationservice.service.handler.auth;


import io.micrometer.core.instrument.Counter;
import org.example.core.auth.TokenRequestedEvent;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationTemplateRepository;
import org.example.notificationservice.service.SanitizerService;
import org.example.notificationservice.utils.DecryptUrl;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ForgotPasswordHandlerTest {
    @Mock
    private DecryptUrl decryptUrl;
    @Mock
    private DynamicCounters counters;
    @Mock
    private TemplateRenderer renderer;
    @Mock
    private SanitizerService sanitizerService;
    @Mock
    private NotificationTemplateRepository templateRepository;

    @InjectMocks
    private ForgotPasswordHandler handler;

    @BeforeEach
    void setup() {
        decryptUrl = mock(DecryptUrl.class);
        counters = mock(DynamicCounters.class);
        renderer = mock(TemplateRenderer.class);
        sanitizerService = mock(SanitizerService.class);
        templateRepository = mock(NotificationTemplateRepository.class);

        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);

        handler = new ForgotPasswordHandler(decryptUrl, counters, renderer, sanitizerService, templateRepository);
    }

    @Test
    void handle_shouldReturnNotification() {
        //given
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(),
                "password-forgot",
                "type",
                "category",
                "Subject {{email}}",
                "Body {{resetUrl}}",
                null,
                null
        );
        when(templateRepository.findByCode("password-forgot")).thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap())).thenReturn("rendered");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("sanitized");
        when(decryptUrl.getDecryptedUrl(any(TokenRequestedEvent.class), isNull(), isNull()))
                .thenReturn("http://auth.test/confirm/123");
        TokenRequestedEvent event = new TokenRequestedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "user@mail.ru",
                "changed",
                "type",
                LocalDateTime.now(),
                "token123",
                ""
        );

        //when
        List<Notification> notifications = handler.handle(event);

        //then
        assertThat(notifications).hasSize(1);
        Notification notification = notifications.get(0);
        assertThat(notification.getTitle()).isEqualTo("sanitized");
        assertThat(notification.getBody()).isEqualTo("sanitized");
        assertThat(notification.getMetadata()).containsEntry("templateCode", "password-forgot");
        assertThat(notification.getSourceEventType()).isEqualTo(handler.eventType().getCode());
        verify(decryptUrl).getDecryptedUrl(event, null, null);
        verify(counters).counter(eq("notification.handler.processed_total"), any());
    }
}