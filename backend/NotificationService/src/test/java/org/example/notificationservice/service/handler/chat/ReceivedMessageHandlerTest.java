package org.example.notificationservice.service.handler.chat;

import io.micrometer.core.instrument.Counter;
import org.example.core.chat.SentMessageEvent;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReceivedMessageHandlerTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private TemplateRenderer renderer;
    @Mock
    private SanitizerService sanitizerService;
    @Mock
    private NotificationTemplateRepository templateRepository;

    @InjectMocks
    private ReceivedMessageHandler handler;

    @BeforeEach
    void setup() {
        counters = mock(DynamicCounters.class);
        renderer = mock(TemplateRenderer.class);
        sanitizerService = mock(SanitizerService.class);
        templateRepository = mock(NotificationTemplateRepository.class);
        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);
        handler = new ReceivedMessageHandler(counters, renderer, sanitizerService, templateRepository);
    }

    @Test
    void handle_shouldReturnNotificationsForParticipants() {
        //given
        UUID fromUserId = UUID.randomUUID();
        UUID participant1 = UUID.randomUUID();
        UUID participant2 = UUID.randomUUID();
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(),
                "message-received",
                "type",
                "category",
                "Subject {{senderDisplayName}}",
                "Body {{conversationUrl}}",
                null,
                null
        );
        when(templateRepository.findByCode("message-received")).thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap())).thenReturn("rendered");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("sanitized");
        SentMessageEvent event = new SentMessageEvent(
                UUID.randomUUID(),
                fromUserId,
                UUID.randomUUID(),
                "Sender Name",
                List.of(participant1, participant2)
        );

        //when
        List<Notification> notifications = handler.handle(event);

        //then
        assertThat(notifications).hasSize(2);
        for (Notification n : notifications) {
            assertThat(n.getTitle()).isEqualTo("sanitized");
            assertThat(n.getBody()).isEqualTo("sanitized");
            assertThat(n.getMetadata()).containsEntry("templateCode", "message-received");
        }
        verify(counters).counter(eq("notification.handler.processed_total"), any());
    }
}