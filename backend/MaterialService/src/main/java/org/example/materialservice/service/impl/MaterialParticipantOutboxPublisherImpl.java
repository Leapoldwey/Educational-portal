package org.example.materialservice.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.core.material.AddedParticipantEvent;
import org.example.core.material.RemovedParticipantEvent;
import org.example.materialservice.entity.Material;
import org.example.materialservice.entity.MaterialRecipient;
import org.example.materialservice.entity.OutboxEvent;
import org.example.materialservice.repository.OutboxEventRepository;
import org.example.materialservice.service.MaterialParticipantOutboxPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MaterialParticipantOutboxPublisherImpl implements MaterialParticipantOutboxPublisher {
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxEventRepository;

    @Override
    public void participantAdded(Material material, List<MaterialRecipient> materialRecipient) {
        List<OutboxEvent> events = new ArrayList<>(materialRecipient.size());

        for (MaterialRecipient recipient : materialRecipient) {
            if (recipient.getRecipientId().equals(material.getTutorId())) {
                continue;
            }

            AddedParticipantEvent event = new AddedParticipantEvent(
                    UUID.randomUUID(),
                    material.getTutorId(),
                    recipient.getRecipientId(),
                    material.getTitle(),
                    material.getId(),
                    recipient.getAssignedAt()
            );

            Map<String, Object> payload = objectMapper.convertValue(event, new TypeReference<>() {
            });

            OutboxEvent outboxEvent = new OutboxEvent(
                    UUID.randomUUID(),
                    "material-recipient",
                    recipient.getId(),
                    "materialParticipant.added",
                    payload,
                    LocalDateTime.now());

            events.add(outboxEvent);
        }

        outboxEventRepository.saveAll(events);
    }

    @Override
    public void participantRemoved(Material material, MaterialRecipient recipient) {
        RemovedParticipantEvent event = new RemovedParticipantEvent(
                UUID.randomUUID(),
                material.getTutorId(),
                recipient.getRecipientId(),
                material.getTitle(),
                Instant.now()
        );

        Map<String, Object> payload = objectMapper.convertValue(event, new TypeReference<>() {
        });

        outboxEventRepository.save(
                new OutboxEvent(
                        UUID.randomUUID(),
                        "material-recipient",
                        recipient.getId(),
                        "materialParticipant.removed",
                        payload,
                        LocalDateTime.now())
        );
    }
}
