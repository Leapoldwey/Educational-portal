package org.example.tutorservice.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class TutorEventsProcessedEventRepositoryImpl implements TutorEventsProcessedEventRepository {
    private final JdbcTemplate jdbc;

    @Override
    public boolean insertIfNotExists(UUID id, String eventType, UUID aggregateId) {
        String sql =
                "INSERT INTO tutor_events_processeds (id, event_type, aggregate_id) " +
                "VALUES (?, ?, ?) ON CONFLICT DO NOTHING";
        int updated = jdbc.update(sql, id, eventType, aggregateId);
        return updated == 1;
    }
}
