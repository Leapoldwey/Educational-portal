package org.example.reviewservice.service;

import org.example.reviewservice.dto.TutorRatingAggregateDto;

import java.util.UUID;

public interface TutorRatingAggregateService {
    TutorRatingAggregateDto findByTutorId(UUID tutorId);
}
