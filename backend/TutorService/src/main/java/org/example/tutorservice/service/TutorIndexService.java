package org.example.tutorservice.service;

import lombok.RequiredArgsConstructor;
import org.example.tutorservice.entity.TutorDocument;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.UpdateQuery;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TutorIndexService {
    private final ElasticsearchOperations operations;
    private static final IndexCoordinates INDEX = IndexCoordinates.of("tutors");

    public void saveFullDocument(TutorDocument doc) {
        operations.save(doc, INDEX);
    }

    public void deleteById(UUID id) {
        operations.delete(id.toString(), INDEX);
    }

    public void updateAvgRating(UUID tutorId, Map<String, Object> partial) {
        Document document = Document.from(partial);

        UpdateQuery updateQuery = UpdateQuery.builder(tutorId.toString())
                .withDocument(document)
                .withDocAsUpsert(false)
                .build();

        operations.update(updateQuery, INDEX);
    }
}
