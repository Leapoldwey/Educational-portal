package org.example.reviewservice.mapper;

import org.example.reviewservice.dto.*;
import org.example.reviewservice.entity.Review;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ReviewMapper {
    Review toEntity(CreatingReview creatingReview);

    ReviewDto toDto(Review review);

    CreatedReview toCreatedDto(Review review);

    UpdatedReview toUpdatedDto(Review review);

    void updatingFromDto(UpdatingReview updatingReview, @MappingTarget Review review);
}

