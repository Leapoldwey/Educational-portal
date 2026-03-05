package org.example.tutorservice.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.tutorservice.entity.TutorDocument;
import org.example.tutorservice.service.TutorDocumentBuilder;
import org.example.tutorservice.service.TutorIndexService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TutorIndexingConsumer {
    private final TutorIndexService indexService;
    private final ObjectMapper objectMapper;
    private final TutorDocumentBuilder builder;

    @KafkaListener(topics = "tutor.events", groupId = "tutor-indexer",
            containerFactory = "tutorKafkaListenerContainerFactory")
    public void consumeTutor(@Payload String payload,
                        @Header("event_type") String eventType) {
        UUID tutorId = extractTutorId(payload);

        if (tutorId == null) {
            log.info("Tutor id is null. Skipping review.");
            return;
        }

        if ("tutor.created".equals(eventType) || "tutor.updated".equals(eventType)) {
            TutorDocument doc = builder.buildWhenUpdatedTutor(tutorId);
            if (doc != null) {
                indexService.saveFullDocument(doc);
            } else {
                indexService.deleteById(tutorId);
            }
        } else if ("tutor.deleted".equals(eventType)) {
            indexService.deleteById(tutorId);
        } else {
        }
    }

    @KafkaListener(topics = "review.events", groupId = "tutor-indexer",
            containerFactory = "tutorKafkaListenerContainerFactory")
    public void consumeReview(@Payload String payload) {
        UUID tutorId = extractTutorId(payload);

        if (tutorId == null) {
            log.info("Tutor id is null. Skipping review.");
            return;
        }

        Map<String,Object> reviewPartial = builder.buildPartialForReview(tutorId);

        indexService.updateAvgRating(tutorId, reviewPartial);
    }

    private UUID extractTutorId(String payload) {
        String current = payload;
        IOException lastException = null;

        for (int i = 0; i < 5; i++) {
            try {
                JsonNode node = objectMapper.readTree(current);
                JsonNode tutorIdNode = node.get("tutorId");

                if (tutorIdNode == null) {
                    try {
                        current = objectMapper.readValue(current, String.class);
                        log.debug("Attempt {}: Unwrapped to: {}", i, current);
                    } catch (JsonProcessingException inner) {
                        log.debug("Cannot unwrap further, stopping");
                        break;
                    }
                } else {
                    return UUID.fromString(tutorIdNode.asText());
                }

            } catch (IOException e) {
                lastException = e;
                log.debug("Attempt {}: Failed to parse as JSON: {}", i, current);
            }
        }

        if (lastException != null) {
            log.info("Failed to extract tutorId after multiple attempts", lastException);
        }

        return null;
    }
}
