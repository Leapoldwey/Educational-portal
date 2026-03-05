package org.example.tutorservice.mapper;

import org.example.tutorservice.dto.tutorSubject.*;
import org.example.tutorservice.entity.TutorSubject;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", uses = {SubjectMapper.class})
public interface TutorSubjectMapper {
    TutorSubject toEntity(CreatingTutorSubject creatingTutorSubject);

    @Mapping(target = "tutorId", source = "tutor.id")
    @Mapping(target = "subjectId", source = "subject.id")
    TutorSubjectDto toDto(TutorSubject tutorSubject);

    @Mapping(target = "tutorId", source = "tutor.id")
    @Mapping(target = "subjectId", source = "subject.id")
    TutorSubjectDtos toDtos(TutorSubject tutorSubject);

    @Mapping(target = "tutorId", source = "tutor.id")
    @Mapping(target = "subjectId", source = "subject.id")
    CreatedTutorSubject toCreatedDto(TutorSubject tutorSubject);

    @Mapping(target = "tutorId", source = "tutor.id")
    @Mapping(target = "subjectId", source = "subject.id")
    UpdatedTutorSubject toUpdatedDto(TutorSubject tutorSubject);

    void updatingFromDto(UpdatingTutorSubject updatingTutorSubject, @MappingTarget TutorSubject tutorSubject);
}
