package org.example.notificationservice.service.handler.material;

import io.micrometer.core.instrument.Counter;
import org.example.core.material.AddedParticipantEvent;
import org.example.notificationservice.dto.TutorDto;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.enums.EventType;
import org.example.notificationservice.enums.SanitizationContext;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationTemplateRepository;
import org.example.notificationservice.service.SanitizerService;
import org.example.notificationservice.service.client.TutorClient;
import org.example.notificationservice.utils.TemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddedMaterialRecipientHandlerTest {
    @Mock
    private TutorClient tutorClient;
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
    private AddedMaterialRecipientHandler handler;

    private NotificationTemplate template;
    private AddedParticipantEvent event;
    private final String templateCode = "material-added";
    private final UUID eventId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();
    private final UUID tutorId = UUID.randomUUID();
    private final UUID materialId = UUID.randomUUID();
    private final String materialTitle = "New Material";
    private final Instant addedAt = Instant.now();

    @BeforeEach
    void setUp() throws Exception {
        template = new NotificationTemplate();
        template.setId(UUID.randomUUID());
        template.setCode(templateCode);
        template.setSubjectTemplate("New material from {{tutorName}}");
        template.setBodyTemplate("<p>Check out {{title}}</p>");

        event = new AddedParticipantEvent(
                eventId,
                tutorId,
                studentId,
                "title",
                materialId,
                addedAt
        );
        setField(handler, "baseMaterialUrl", "https://example.com");
        setField(handler, "materialsUri", "/materials");

        lenient().when(counters.counter(anyString(), any())).thenReturn(counter);
    }

    private void setField(Object target, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    void handle_shouldHandleTutorNotFound() {
        // given
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.empty());
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title", "Sanitized Body");

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);

        verify(renderer).render(eq(template.getSubjectTemplate()), argThat(vars ->
                "".equals(vars.get("tutorName"))
        ));
        verify(tutorClient).findByTutorId(tutorId);
    }

    @Test
    void handle_shouldHandleNullTitle() {
        // given
        event = new AddedParticipantEvent(
                eventId,
                tutorId,
                studentId,
                null,
                materialId,
                addedAt
        );
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.empty());
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title", "Sanitized Body");
        String expectedUrl = "https://example.com/materials/" + materialId;

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);
        Notification notification = result.get(0);

        verify(renderer).render(eq(template.getSubjectTemplate()), argThat(vars ->
                expectedUrl.equals(vars.get("materialUrl")) &&
                        "".equals(vars.get("tutorName")) &&
                        "Новый материал".equals(vars.get("title"))
        ));
        assertThat(notification.getMetadata()).containsEntry("title", "Новый материал");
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
        verifyNoInteractions(tutorClient, renderer, sanitizerService, counters);
    }

    @Test
    void shouldReturnCorrectEventTypeAndClass() {
        assertThat(handler.eventType()).isEqualTo(EventType.MATERIAL_PARTICIPANT_ADDED);
        assertThat(handler.eventClass()).isEqualTo(AddedParticipantEvent.class);
    }

    @Test
    void shouldUseCorrectSanitizationContexts() {
        // given
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.empty());
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized");

        // when
        handler.handle(event);

        // then
        verify(sanitizerService).sanitize(eq("Rendered Title"), eq(SanitizationContext.NOTIFICATION_TEXT));
        verify(sanitizerService).sanitize(eq("Rendered Body"), eq(SanitizationContext.NOTIFICATION_HTML));
    }

    @Test
    void handle_shouldHandleEmptyTitle() {
        // given
        event = new AddedParticipantEvent(
                eventId,
                tutorId,
                studentId,
                "",
                materialId,
                addedAt
        );

        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.empty());
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title", "Sanitized Body");

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);

        verify(renderer).render(eq(template.getSubjectTemplate()), argThat(vars ->
                "".equals(vars.get("title"))
        ));
    }

    @Test
    void handle_shouldHandleTutorWithNullDisplayName() {
        // given
        TutorDto tutorDto = new TutorDto(
                tutorId, UUID.randomUUID(), ""
        );
        when(templateRepository.findByCode(templateCode)).thenReturn(Optional.of(template));
        when(tutorClient.findByTutorId(tutorId)).thenReturn(Optional.of(tutorDto));
        when(renderer.render(anyString(), anyMap())).thenReturn("Rendered Title", "Rendered Body");
        when(sanitizerService.sanitize(anyString(), any())).thenReturn("Sanitized Title", "Sanitized Body");

        // when
        List<Notification> result = handler.handle(event);

        // then
        assertThat(result).hasSize(1);

        verify(renderer).render(eq(template.getSubjectTemplate()), argThat(vars ->
                "".equals(vars.get("tutorName"))
        ));
    }
}