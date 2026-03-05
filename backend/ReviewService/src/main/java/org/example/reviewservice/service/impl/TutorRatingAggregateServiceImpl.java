package org.example.reviewservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.reviewservice.dto.TutorRatingAggregateDto;
import org.example.reviewservice.entity.TutorRatingAggregate;
import org.example.reviewservice.mapper.TutorRatingAggregateMapper;
import org.example.reviewservice.repository.TutorRatingAggregateRepository;
import org.example.reviewservice.service.TutorRatingAggregateService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TutorRatingAggregateServiceImpl implements TutorRatingAggregateService {
    private final TutorRatingAggregateMapper tutorRatingAggregateMapper;
    private final TutorRatingAggregateRepository aggregateRepository;

    @Override
    @Cacheable(
            cacheNames = "tutorRatingAggregate",
            key = "#tutorId"
    )
    public TutorRatingAggregateDto findByTutorId(UUID tutorId) {
        TutorRatingAggregate aggregate = aggregateRepository.findByTutorId(tutorId)
                .orElseGet(() -> new TutorRatingAggregate(
                        tutorId,
                        BigDecimal.ZERO,
                        0,
                        Instant.now())
                );
        return  tutorRatingAggregateMapper.toDto(aggregate);
    }

    @CacheEvict(
            cacheNames = "tutorRatingAggregate",
            key = "#tutorId"
    )
    public void evict(UUID tutorId) {
    }
}

















