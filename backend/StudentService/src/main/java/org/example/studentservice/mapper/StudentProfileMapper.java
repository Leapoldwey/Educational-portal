package org.example.studentservice.mapper;

import org.example.studentservice.dto.profile.*;
import org.example.studentservice.entity.StudentProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
uses = StudentPreferenceMapper.class)
public interface StudentProfileMapper {
    StudentProfile toEntity(CreatingStudentProfile creatingStudentProfile);

    StudentProfileDto toDto(StudentProfile studentProfile);

    @Mapping(source = "id", target = "studentId")
    StudentSlimDto toSlimDto(StudentProfile studentProfile);

    @Mapping(source = "id", target = "studentId")
    StudentProfileForSearching toSearchDto(StudentProfile studentProfile);

    CreatedStudentProfile toCreatedDto(StudentProfile studentProfile);

    UpdatedStudentProfile toUpdatedDto(StudentProfile studentProfile);

    void updatingFromDto(UpdatingStudentProfile updatingStudentProfile, @MappingTarget StudentProfile studentProfile);
}
