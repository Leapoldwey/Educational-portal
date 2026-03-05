package org.example.tutorservice.mapper;

import org.example.tutorservice.dto.subject.*;
import org.example.tutorservice.entity.Subject;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface SubjectMapper {
    SubjectDto toDto(Subject subject);

    Subject toEntity(CreatingSubject creatingSubject);

    CreatedSubject toCreatedDto(Subject subject);

    UpdatedSubject toUpdatedDto(Subject subject);

    void updatingFromDto(UpdatingSubject updatingSubject, @MappingTarget Subject subject);
}
