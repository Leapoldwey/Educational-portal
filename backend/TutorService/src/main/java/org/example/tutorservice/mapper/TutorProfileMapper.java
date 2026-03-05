package org.example.tutorservice.mapper;

import org.example.tutorservice.dto.profile.*;
import org.example.tutorservice.entity.TutorProfile;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
uses = {
        TutorExperienceMapper.class,
        TutorCredentialMapper.class,
        TutorSubjectMapper.class
})
public interface TutorProfileMapper {
    CreatedTutorProfile toCreatedDto(TutorProfile tutorProfile);

    TutorProfile toEntity(CreatingTutorProfile creatingTutorProfile);

    UpdatedTutorProfile toUpdatedDto(TutorProfile tutorProfile);

    TutorProfileDto toDto(TutorProfile tutorProfile);

    TutorProfileDtos toListDto(TutorProfile tutorProfile);

    void updatingFromDto(UpdatingTutorProfile updatingTutorProfile, @MappingTarget TutorProfile tutorProfile);
}
