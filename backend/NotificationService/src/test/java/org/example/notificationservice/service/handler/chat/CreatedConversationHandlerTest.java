package org.example.notificationservice.service.handler.chat;

import io.micrometer.core.instrument.Counter;
import org.example.core.chat.CreatedConversationEvent;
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
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreatedConversationHandlerTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private TemplateRenderer renderer;
    @Mock
    private SanitizerService sanitizerService;
    @Mock
    private NotificationTemplateRepository templateRepository;

    @InjectMocks
    private CreatedConversationHandler handler;

    @BeforeEach
    void setup() {
        counters = mock(DynamicCounters.class);
        renderer = mock(TemplateRenderer.class);
        sanitizerService = mock(SanitizerService.class);
        templateRepository = mock(NotificationTemplateRepository.class);
        Counter counter = mock(Counter.class);
        when(counters.counter(anyString(), any())).thenReturn(counter);
        handler = new CreatedConversationHandler(counters, renderer, sanitizerService, templateRepository);
    }

    @Test
    void handle_shouldReturnNotificationsForParticipants() {
        //given
        UUID conversationId = UUID.randomUUID();
        UUID fromUserId = UUID.randomUUID();
        UUID participant1 = UUID.randomUUID();
        UUID participant2 = UUID.randomUUID();
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(),
                "conversation-created",
                "type",
                "category",
                "Subject {{senderDisplayName}}",
                "Body {{conversationUrl}}",
                null,
                null
        );
        when(templateRepository.findByCode("conversation-created")).thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap())).thenReturn("rendered");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("sanitized");
        CreatedConversationEvent event = new CreatedConversationEvent(
                UUID.randomUUID(),
                fromUserId,
                conversationId,
                "Sender Name",
                List.of(participant1, participant2)
        );

        //when
        List<Notification> notifications = handler.handle(event);

        //then
        assertThat(notifications).hasSize(2);
        Set<UUID> notifiedUserIds = notifications.stream()
                .map(Notification::getUserId)
                .collect(Collectors.toSet());
        assertThat(notifiedUserIds).containsExactlyInAnyOrder(participant1, participant2);
        assertThat(notifiedUserIds).doesNotContain(fromUserId);
        for (Notification n : notifications) {
            assertThat(n.getTitle()).isEqualTo("sanitized");
            assertThat(n.getBody()).isEqualTo("sanitized");
            assertThat(n.getMetadata()).containsEntry("templateCode", "conversation-created");
        }
        verify(counters).counter(eq("notification.handler.processed_total"), any());
    }
}