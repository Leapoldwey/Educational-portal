package org.example.studentservice.mapper;

import org.example.studentservice.dto.preference.CreatingStudentPreference;
import org.example.studentservice.dto.preference.StudentPreferenceDto;
import org.example.studentservice.dto.preference.UpdatedStudentPreference;
import org.example.studentservice.dto.preference.UpdatingStudentPreference;
import org.example.studentservice.entity.StudentPreference;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface StudentPreferenceMapper {
    @Mapping(target = "studentId", source = "student.id")
    StudentPreferenceDto toDto(StudentPreference studentPreference);

    StudentPreference toEntity(CreatingStudentPreference studentPreferenceDto);

    StudentPreference toEntity(UpdatingStudentPreference updatingStudentPreference);

    @Mapping(target = "studentId", source = "student.id")
    UpdatedStudentPreference toUpdatedDto(StudentPreference studentPreference);

    void updatingFromDto(UpdatingStudentPreference updatingStudentPreference,
                                             @MappingTarget StudentPreference studentPreference);

}
