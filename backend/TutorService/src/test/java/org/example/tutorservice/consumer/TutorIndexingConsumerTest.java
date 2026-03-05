package org.example.tutorservice.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.tutorservice.entity.TutorDocument;
import org.example.tutorservice.service.TutorDocumentBuilder;
import org.example.tutorservice.service.TutorIndexService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorIndexingConsumerTest {
    @Mock
    private TutorIndexService indexService;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private TutorDocumentBuilder builder;

    @InjectMocks
    private TutorIndexingConsumer consumer;

    @Test
    void consumeTutor_created_buildReturnsDoc_savesFullDocument() throws Exception {
        // given
        UUID tutorId = UUID.randomUUID();
        String payload = "{\"tutorId\":\"" + tutorId + "\"}";
        String eventType = "tutor.created";
        JsonNode nodeWithId = new ObjectMapper().readTree(payload);
        when(objectMapper.readTree(payload)).thenReturn(nodeWithId);
        TutorDocument doc = mock(TutorDocument.class);
        when(builder.buildWhenUpdatedTutor(tutorId)).thenReturn(doc);

        // when
        consumer.consumeTutor(payload, eventType);

        // then
        verify(builder).buildWhenUpdatedTutor(tutorId);
        verify(indexService).saveFullDocument(doc);
        verify(indexService, never()).deleteById(any());
    }

    @Test
    void consumeTutor_created_buildReturnsNull_deletesById() throws Exception {
        // given
        UUID tutorId = UUID.randomUUID();
        String payload = "{\"tutorId\":\"" + tutorId + "\"}";
        String eventType = "tutor.updated";
        JsonNode nodeWithId = new ObjectMapper().readTree(payload);
        when(objectMapper.readTree(payload)).thenReturn(nodeWithId);
        when(builder.buildWhenUpdatedTutor(tutorId)).thenReturn(null);

        // when
        consumer.consumeTutor(payload, eventType);

        // then
        verify(builder).buildWhenUpdatedTutor(tutorId);
        verify(indexService).deleteById(tutorId);
        verify(indexService, never()).saveFullDocument(any());
    }

    @Test
    void consumeTutor_deleted_deletesById() throws Exception {
        // given
        UUID tutorId = UUID.randomUUID();
        String payload = "{\"tutorId\":\"" + tutorId + "\"}";
        String eventType = "tutor.deleted";
        JsonNode nodeWithId = new ObjectMapper().readTree(payload);
        when(objectMapper.readTree(payload)).thenReturn(nodeWithId);

        // when
        consumer.consumeTutor(payload, eventType);

        // then
        verify(indexService).deleteById(tutorId);
        verify(builder, never()).buildWhenUpdatedTutor(any());
    }

    @Test
    void consumeTutor_wrappedPayload_unwrapsAndProcesses() throws Exception {
        // given
        UUID tutorId = UUID.randomUUID();
        String inner = "{\"tutorId\":\"" + tutorId + "\"}";
        String payload = new ObjectMapper().writeValueAsString(inner);
        String eventType = "tutor.created";
        JsonNode nodeWithoutId = new ObjectMapper().readTree("{\"other\":1}");
        JsonNode nodeWithId = new ObjectMapper().readTree(inner);
        when(objectMapper.readTree(payload)).thenReturn(nodeWithoutId);
        when(objectMapper.readValue(payload, String.class)).thenReturn(inner);
        when(objectMapper.readTree(inner)).thenReturn(nodeWithId);
        TutorDocument doc = mock(TutorDocument.class);
        when(builder.buildWhenUpdatedTutor(tutorId)).thenReturn(doc);

        // when
        consumer.consumeTutor(payload, eventType);

        // then
        verify(objectMapper).readValue(payload, String.class);
        verify(builder).buildWhenUpdatedTutor(tutorId);
        verify(indexService).saveFullDocument(doc);
    }

    @Test
    void consumeTutor_cannotExtractTutorId_throwsException() throws Exception {
        // given
        String payload = "invalid-json";
        String eventType = "tutor.created";
        when(objectMapper.readTree(anyString())).thenThrow(new RuntimeException("bad"));

        // when & then
        assertThrows(RuntimeException.class, () -> {
            consumer.consumeTutor(payload, eventType);
        });
        verify(indexService, never()).saveFullDocument(any());
        verify(indexService, never()).deleteById(any());
    }

    @Test
    void consumeReview_valid_callsUpdateAvgRating() throws Exception {
        // given
        UUID tutorId = UUID.randomUUID();
        String payload = "{\"tutorId\":\"" + tutorId + "\"}";
        JsonNode nodeWithId = new ObjectMapper().readTree(payload);
        when(objectMapper.readTree(payload)).thenReturn(nodeWithId);
        Map<String, Object> partial = Map.of("avg", 4.5);
        when(builder.buildPartialForReview(tutorId)).thenReturn(partial);

        // when
        consumer.consumeReview(payload);

        // then
        verify(builder).buildPartialForReview(tutorId);
        verify(indexService).updateAvgRating(tutorId, partial);
    }
}