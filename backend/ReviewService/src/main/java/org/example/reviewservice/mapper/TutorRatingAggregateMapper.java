package org.example.reviewservice.mapper;

import org.example.reviewservice.dto.TutorRatingAggregateDto;
import org.example.reviewservice.entity.TutorRatingAggregate;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TutorRatingAggregateMapper {
    TutorRatingAggregateDto toDto(TutorRatingAggregate tutorRatingAggregate);

    TutorRatingAggregate toEntity(TutorRatingAggregateDto tutorRatingAggregateDto);
}
