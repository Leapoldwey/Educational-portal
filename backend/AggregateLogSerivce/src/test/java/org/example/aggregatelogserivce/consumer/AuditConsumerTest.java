package org.example.aggregatelogserivce.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.aggregatelogserivce.service.CentralLogService;
import org.example.core.audit.SavingAuditLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditConsumerTest {
    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private CentralLogService centralLogService;

    @InjectMocks
    private AuditConsumer auditConsumer;

    @Test
    void consumeAudit_validPayload_callsSaveLog() throws Exception {
        // given
        String payload = "{\"username\":\"john\"}";
        UUID auditId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        SavingAuditLog event = new SavingAuditLog(
                UUID.randomUUID(),
                auditId,
                actorId,
                "",
                "",
                LocalDateTime.now(),
                true
        );
        when(objectMapper.readValue(payload, SavingAuditLog.class)).thenReturn(event);

        // when
        auditConsumer.consumeAudit(payload, "SOME_EVENT");

        // then
        verify(centralLogService).saveLog(event);
        verify(objectMapper).readValue(payload, SavingAuditLog.class);
        verifyNoMoreInteractions(centralLogService, objectMapper);
    }

    @Test
    void deserializePossiblyWrapped_wrappedSeveralTimes_success() throws Exception {
        // given
        String wrappedOnce = "{\"username\":\"john\"}";
        String wrappedTwice = "\"" + wrappedOnce.replace("\"", "\\\"") + "\"";
        when(objectMapper.readValue(wrappedTwice, SavingAuditLog.class))
                .thenThrow(new JsonProcessingException("not direct") {});
        when(objectMapper.readValue(wrappedTwice, String.class)).thenReturn(wrappedOnce);
        when(objectMapper.readValue(wrappedOnce, SavingAuditLog.class))
                .thenReturn(new SavingAuditLog(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "",
                        "",
                        LocalDateTime.now(),
                        true
                ));

        // when
        SavingAuditLog result = auditConsumer.deserializePossiblyWrapped(wrappedTwice);

        // then
        assertThat(result).isNotNull();
        verify(objectMapper).readValue(wrappedTwice, SavingAuditLog.class);
        verify(objectMapper).readValue(wrappedTwice, String.class);
        verify(objectMapper).readValue(wrappedOnce, SavingAuditLog.class);
    }

    @Test
    void deserializePossiblyWrapped_invalid_throws() throws Exception {
        // given
        String bad = "bad-json";
        JsonProcessingException e1 = new JsonProcessingException("a") {};
        JsonProcessingException e2 = new JsonProcessingException("b") {};
        when(objectMapper.readValue(bad, SavingAuditLog.class)).thenThrow(e1);
        when(objectMapper.readValue(bad, String.class)).thenThrow(e2);

        // when / then
        assertThatThrownBy(() -> auditConsumer.deserializePossiblyWrapped(bad))
                .isInstanceOf(JsonProcessingException.class)
                .isSameAs(e1);
    }
}