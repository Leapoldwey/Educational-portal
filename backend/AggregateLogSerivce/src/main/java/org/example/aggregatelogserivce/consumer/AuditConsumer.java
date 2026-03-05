package org.example.aggregatelogserivce.consumer;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.aggregatelogserivce.service.CentralLogService;
import org.example.core.audit.SavingAuditLog;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;

@Configuration
@RequiredArgsConstructor
public class AuditConsumer {
    private final ObjectMapper objectMapper;
    private final CentralLogService centralLogService;

    @KafkaListener(topics = "audit.events", groupId = "aggregate-audit",
            containerFactory = "stringKafkaListenerContainerFactory")
    public void consumeAudit(@Payload String payload,
                             @Header("event_type") String eventType) throws JsonProcessingException {
        SavingAuditLog event = deserializePossiblyWrapped(payload);
        centralLogService.saveLog(event);
    }

    SavingAuditLog deserializePossiblyWrapped(String payload) throws JsonProcessingException {
        String current = payload;
        JsonProcessingException last = null;
        for (int i = 0; i < 5; i++) {
            try {
                return objectMapper.readValue(current, SavingAuditLog.class);
            } catch (JsonProcessingException e) {
                last = e;
                try {
                    current = objectMapper.readValue(current, String.class);
                } catch (JsonProcessingException inner) {
                    break;
                }
            }
        }
        throw last;
    }
}
