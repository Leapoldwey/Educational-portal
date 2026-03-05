package org.example.notificationservice.service.impl;

import org.example.core.audit.SavingAuditLog;
import org.example.notificationservice.entity.AuditLog;
import org.example.notificationservice.repository.AuditLogRepository;
import org.example.notificationservice.service.OutboxPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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
    void log_detailsContainSuccess_truePassedToOutbox() {
        //given
        UUID actorId = UUID.randomUUID();
        String action = "TEST_ACTION";
        String entityType = "TestEntity";
        Map<String, Object> details = new HashMap<>();
        details.put("success", Boolean.TRUE);
        details.put("info", "test");
        when(auditLogRepository.save(any(AuditLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        //when
        service.log(actorId, action, entityType, details);

        //then
        verify(auditLogRepository).save(auditLogCaptor.capture());
        AuditLog saved = auditLogCaptor.getValue();
        assertThat(saved.getAction()).isEqualTo(action);
        assertThat(saved.getEntityType()).isEqualTo(entityType);
        assertThat(saved.getDetails()).isSameAs(details);
        assertThat(saved.getCreatedAt()).isNotNull();
        verify(outboxPublisher).saveAudit(savingAuditCaptor.capture());
        SavingAuditLog savedOutbox = savingAuditCaptor.getValue();
        assertThat(savedOutbox.actorId()).isEqualTo(actorId);
        assertThat(savedOutbox.action()).isEqualTo(action);
        assertThat(savedOutbox.entityType()).isEqualTo(entityType);
        assertThat(savedOutbox.success()).isTrue();
        assertThat(savedOutbox.createdAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void log_detailsHaveNoSuccess_falsePassedToOutbox() {
        //given
        UUID actorId = UUID.randomUUID();
        String action = "ANOTHER";
        String entityType = "Entity";
        Map<String, Object> details = new HashMap<>();
        when(auditLogRepository.save(any(AuditLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // when
        service.log(actorId, action, entityType, details);

        //then
        verify(auditLogRepository).save(auditLogCaptor.capture());
        AuditLog saved = auditLogCaptor.getValue();
        assertThat(saved.getDetails()).isSameAs(details);
        verify(outboxPublisher).saveAudit(savingAuditCaptor.capture());
        SavingAuditLog savedOutbox = savingAuditCaptor.getValue();
        assertThat(savedOutbox.success()).isFalse();
        assertThat(savedOutbox.actorId()).isEqualTo(actorId);
        assertThat(savedOutbox.action()).isEqualTo(action);
    }

    @Test
    void log_repositoryThrows_exceptionIsCaughtAndOutboxNotCalled() {
        //given
        UUID actorId = UUID.randomUUID();
        String action = "FAIL_CASE";
        String entityType = "X";
        Map<String, Object> details = Map.of("success", true);
        when(auditLogRepository.save(any(AuditLog.class))).thenThrow(new RuntimeException("db down"));

        //when
        service.log(actorId, action, entityType, details);

        //then
        verify(auditLogRepository).save(any(AuditLog.class));
        verifyNoInteractions(outboxPublisher);
    }
}