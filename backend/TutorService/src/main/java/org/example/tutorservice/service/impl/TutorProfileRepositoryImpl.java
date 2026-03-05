package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.repository.TutorProfileRepositoryCustom;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class TutorProfileRepositoryImpl implements TutorProfileRepositoryCustom {
    private final JdbcTemplate jdbc;
    private final MeterRegistry registry;

    @Override
    public void incrementViewsBatch(Map<UUID, Long> deltas) {
        if (deltas == null || deltas.isEmpty()) {
            return;
        }

        StringBuilder values = new StringBuilder();
        List<Object> params = new ArrayList<>(deltas.size() * 2);

        int i = 0;
        for (Map.Entry<UUID, Long> e : deltas.entrySet()) {
            if (i++ > 0) values.append(", ");
            values.append("(?, ?)");
            params.add(e.getKey().toString());
            params.add(e.getValue());
        }

        String sql = "UPDATE tutor_profiles t SET views = COALESCE(t.views, 0) + v.delta " +
                "FROM (VALUES " + values + ") AS v(id, delta) " +
                "WHERE t.id = v.id::uuid";

        jdbc.update(sql, params.toArray());

        registry.counter("tutor_profiles.views_batch").increment();
    }
}
