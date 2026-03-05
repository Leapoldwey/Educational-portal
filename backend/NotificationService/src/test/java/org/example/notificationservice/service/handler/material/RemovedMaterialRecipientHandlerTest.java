package org.example.notificationservice.service.handler.material;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.core.material.RemovedParticipantEvent;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RemovedMaterialRecipientHandlerTest {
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
    private RemovedMaterialRecipientHandler handler;

    private NotificationTemplate template;
    private RemovedParticipantEvent event;
    private final String templateCode = "material-removed";
    private final UUID eventId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();
    private final UUID tutorId = UUID.randomUUID();
    private final String materialTitle = "Test Material";
    private final Instant removedAt = Instant.now();

    @BeforeEach
    void setUp() {
        template = new NotificationTemplate();
        template.setId(UUID.randomUUID());
        template.setCode(templateCode);
        template.setSubjectTemplate("Material {{title}} was removed");
        template.setBodyTemplate("<p>Material {{title}} was removed at {{removedAt}}</p>");

        event = new RemovedParticipantEvent(
                eventId,
                tutorId,
                studentId,
                materialTitle,
                removedAt
        );

        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    @Test
    void handle_shouldCreateNotificationForRemovedMaterial() {
        // given
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title", "Sanitized Body");

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);
        Notification notification = result.get(0);
        assertThat(notification.getUserId()).isEqualTo(studentId);
        assertThat(notification.getTitle()).isEqualTo("Sanitized Title");
        assertThat(notification.getBody()).isEqualTo("Sanitized Body");
        assertThat(notification.getSourceEventType()).isEqualTo(EventType.MATERIAL_PARTICIPANT_REMOVED.getCode());
        assertThat(notification.getSourceEventId()).isEqualTo(eventId);
        Map<String, String> metadata = notification.getMetadata();
        assertThat(metadata)
                .containsEntry("templateCode", templateCode)
                .containsEntry("title", materialTitle)
                .containsEntry("senderId", tutorId.toString());
        verify(templateRepository).findByCode(templateCode);
        verify(renderer, times(2)).render(anyString(), anyMap());
        verify(sanitizerService, times(2)).sanitize(anyString(), any());
        verify(counters).counter("notification.handler.processed_total",
                Tags.of("event", EventType.MATERIAL_PARTICIPANT_REMOVED.getCode(), "result", "success"));
        verify(counter).increment();
    }

    @Test
    void handle_shouldHandleNullTitle() {
        // given
        event = new RemovedParticipantEvent(
                eventId,
                studentId,
                tutorId,
                null,
                removedAt
        );
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title");

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);
        Notification notification = result.get(0);
        verify(renderer).render(eq(template.getSubjectTemplate()), argThat(vars ->
                vars.containsKey("title") && "".equals(vars.get("title"))
        ));
        assertThat(notification.getMetadata()).containsEntry("title", "");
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
        verifyNoInteractions(renderer, sanitizerService, counters);
    }

    @Test
    void shouldReturnCorrectEventTypeAndClass() {
        assertThat(handler.eventType()).isEqualTo(EventType.MATERIAL_PARTICIPANT_REMOVED);
        assertThat(handler.eventClass()).isEqualTo(RemovedParticipantEvent.class);
    }

    @Test
    void shouldUseCorrectSanitizationContexts() {
        // given
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized");

        // when
        handler.handle(event);

        // then
        verify(sanitizerService).sanitize(eq("Rendered Title"), eq(SanitizationContext.NOTIFICATION_TEXT));
        verify(sanitizerService).sanitize(eq("Rendered Body"), eq(SanitizationContext.NOTIFICATION_HTML));
    }
}