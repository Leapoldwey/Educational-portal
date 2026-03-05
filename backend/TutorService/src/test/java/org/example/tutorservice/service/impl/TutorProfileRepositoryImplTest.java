package org.example.tutorservice.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorProfileRepositoryImplTest {
    @Mock
    private JdbcTemplate jdbc;
    @Mock
    private MeterRegistry registry;
    @Mock
    private Counter counter;

    @InjectMocks
    private TutorProfileRepositoryImpl repository;

    @Test
    void incrementViewsBatch_nullOrEmpty_noInteraction() {
        //given
        repository.incrementViewsBatch(null);
        repository.incrementViewsBatch(Collections.emptyMap());

        //when / then
        verifyNoInteractions(jdbc);
        verifyNoInteractions(registry);
    }

    @Test
    void incrementViewsBatch_valid_invokesJdbcUpdateAndIncrementsMetric() {
        //given
        Map<UUID, Long> deltas = new LinkedHashMap<>();
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        deltas.put(id1, 5L);
        deltas.put(id2, 7L);
        when(registry.counter("tutor_profiles.views_batch")).thenReturn(counter);
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(2);

        //when
        repository.incrementViewsBatch(deltas);

        // then
        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> argsCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).update(sqlCaptor.capture(), argsCaptor.capture());
        String sql = sqlCaptor.getValue();
        assertTrue(sql.startsWith("UPDATE tutor_profiles t SET views = COALESCE(t.views, 0) + v.delta"));
        assertTrue(sql.contains("FROM (VALUES"));
        assertTrue(sql.contains("(?, ?)"));
        Object[] args = argsCaptor.getValue();
        assertEquals(4, args.length);
        assertEquals(id1.toString(), args[0]);
        assertEquals(5L, args[1]);
        assertEquals(id2.toString(), args[2]);
        assertEquals(7L, args[3]);
        verify(counter).increment();
    }
}