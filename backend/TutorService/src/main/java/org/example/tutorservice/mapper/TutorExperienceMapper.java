package org.example.tutorservice.mapper;

import org.example.tutorservice.dto.experience.*;
import org.example.tutorservice.entity.TutorExperience;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface TutorExperienceMapper {
    TutorExperience toEntity(CreatingTutorExperience creatingTutorExperience);

    @Mapping(target = "tutorId", source = "tutor.id")
    TutorExperienceDto toDto(TutorExperience tutorExperience);

    @Mapping(target = "tutorId", source = "tutor.id")
    CreatedTutorExperience toCreatedDto(TutorExperience tutorExperience);

    @Mapping(target = "tutorId", source = "tutor.id")
    UpdatedTutorExperience toUpdatedDto(TutorExperience tutorExperience);

    void updatingFromDto(UpdatingTutorExperience updatingTutorExperience, @MappingTarget TutorExperience te);
}
