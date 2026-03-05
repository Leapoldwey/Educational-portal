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

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChangeEmailHandlerTest {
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
    void handle_shouldUseDecryptedUrl() {
        //given
        DecryptUrl decryptUrl = mock(DecryptUrl.class);
        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);
        ChangeEmailHandler handler = new ChangeEmailHandler(
                decryptUrl, counters, renderer, sanitizerService, templateRepository
        );
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(),
                "email-changing",
                "email",
                "emailchange",
                "Change subject {{email}}",
                "Change body with url {{url}}",
                Instant.now(),
                Instant.now()
        );
        when(templateRepository.findByCode("email-changing")).thenReturn(Optional.of(template));
        when(decryptUrl.getDecryptedUrl(any(TokenRequestedEvent.class), isNull(), isNull()))
                .thenReturn("http://auth.test/confirm/123");
        when(renderer.render(anyString(), anyMap())).thenReturn("rendered");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("sanitized");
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
        assertThat(notifications.get(0).getBody()).isEqualTo("sanitized");
        verify(decryptUrl).getDecryptedUrl(
                event,
                null,
                null
        );
    }
}