package org.example.tutorservice.mapper;

import org.example.tutorservice.dto.credential.*;
import org.example.tutorservice.entity.TutorCredential;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface TutorCredentialMapper {
    @Mapping(target = "tutorId", source = "tutor.id")
    TutorCredentialDto toDto(TutorCredential tutorCredential);

    TutorCredential toEntity(CreatingTutorCredential creatingTutorCredential);

    @Mapping(target = "tutorId", source = "tutor.id")
    CreatedTutorCredential toCreatedDto(TutorCredential tutorCredential);

    @Mapping(target = "tutorId", source = "tutor.id")
    UpdatedTutorCredential toUpdatedDto(TutorCredential tutorCredential);

    void updatingFromDto(UpdatingTutorCredential updatingTutorCredential, @MappingTarget TutorCredential dto);
}

