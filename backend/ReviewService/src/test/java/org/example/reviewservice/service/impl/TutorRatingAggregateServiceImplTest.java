package org.example.reviewservice.service.impl;

import org.example.reviewservice.dto.TutorRatingAggregateDto;
import org.example.reviewservice.entity.TutorRatingAggregate;
import org.example.reviewservice.mapper.TutorRatingAggregateMapper;
import org.example.reviewservice.repository.TutorRatingAggregateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.annotation.Cacheable;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorRatingAggregateServiceImplTest {
    @Mock
    private TutorRatingAggregateMapper mapper;
    @Mock
    private TutorRatingAggregateRepository repository;

    @InjectMocks
    private TutorRatingAggregateServiceImpl service;

    @Test
    void findByTutorId_exists_returnDto() {
        //given
        UUID tutorId = UUID.randomUUID();
        TutorRatingAggregate aggregate =
                new TutorRatingAggregate(tutorId, BigDecimal.TEN, 2, Instant.now());
        TutorRatingAggregateDto dto = new TutorRatingAggregateDto(tutorId, BigDecimal.TEN, 2, Instant.now());
        when(repository.findByTutorId(tutorId)).thenReturn(Optional.of(aggregate));
        when(mapper.toDto(aggregate)).thenReturn(dto);

        // when
        TutorRatingAggregateDto result = service.findByTutorId(tutorId);

        //then
        assertThat(result).isEqualTo(dto);
    }

    @Test
    void findByTutorId_notExists_createEmptyAggregate() {
        //given
        UUID tutorId = UUID.randomUUID();
        when(repository.findByTutorId(tutorId)).thenReturn(Optional.empty());
        when(mapper.toDto(any())).thenReturn(new TutorRatingAggregateDto(tutorId, BigDecimal.TEN, 2, Instant.now()));

        //when
        TutorRatingAggregateDto result = service.findByTutorId(tutorId);

        //then
        assertThat(result.tutorId()).isEqualTo(tutorId);
    }

    @Test
    void verifyCacheableAnnotation() throws Exception {
        //given
        Method method = TutorRatingAggregateServiceImpl.class
                .getMethod("findByTutorId", UUID.class);

        //when
        Cacheable cacheable = method.getAnnotation(Cacheable.class);

        //then
        assertThat(cacheable).isNotNull();
        assertThat(cacheable.cacheNames())
                .containsExactly("tutorRatingAggregate");
        assertThat(cacheable.key()).isEqualTo("#tutorId");
    }
}