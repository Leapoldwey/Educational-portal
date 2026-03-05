package org.example.videointegrationservice.service.impl;
import org.example.core.audit.SavingAuditLog;
import org.example.videointegrationservice.entity.AuditLog;
import org.example.videointegrationservice.repository.AuditLogRepository;
import org.example.videointegrationservice.service.OutboxPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceImplTest {
    @Mock
    private OutboxPublisher outboxPublisher;
    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditServiceImpl service;

    @Captor
    private ArgumentCaptor<AuditLog> auditLogCaptor;
    @Captor
    private ArgumentCaptor<SavingAuditLog> savingAuditCaptor;

    @Test
    void log_whenSuccessTrue_savesAuditAndPublishesEvent() {
        // given
        UUID actorId = UUID.randomUUID();
        String action = "CREATE";
        String entityType = "TestEntity";
        Map<String, Object> details = Map.of("success", true, "foo", "bar");
        when(auditLogRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        service.log(actorId, action, entityType, details);

        // then
        verify(auditLogRepository).save(auditLogCaptor.capture());
        AuditLog saved = auditLogCaptor.getValue();
        assertThat(saved.getAction()).isEqualTo(action);
        assertThat(saved.getEntityType()).isEqualTo(entityType);
        assertThat(saved.getDetails()).containsEntry("foo", "bar");
        assertThat(saved.getCreatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
        verify(outboxPublisher).saveAudit(savingAuditCaptor.capture());
        SavingAuditLog ev = savingAuditCaptor.getValue();
        assertThat(ev.actorId()).isEqualTo(actorId);
        assertThat(ev.action()).isEqualTo(action);
        assertThat(ev.entityType()).isEqualTo(entityType);
        assertThat(ev.success()).isTrue();
        assertThat(ev.createdAt()).isNotNull();
    }

    @Test
    void log_whenRepositoryThrows_shouldNotPropagateException_andNotPublishEvent() {
        // given
        UUID actorId = UUID.randomUUID();
        Map<String, Object> details = Map.of();

        doThrow(new RuntimeException("db down")).when(auditLogRepository).save(any());

        // when / then
        assertThatCode(() -> service.log(actorId, "ACT", "E", details)).doesNotThrowAnyException();
        verify(auditLogRepository).save(any());
        verifyNoInteractions(outboxPublisher);
    }
}