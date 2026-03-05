package org.example.scheduleservice.mapper;

import org.example.scheduleservice.dto.studentReminder.*;
import org.example.scheduleservice.entity.StudentReminder;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface StudentReminderMapper {
    StudentReminder toEntity(CreatingStudentReminder creatingStudentReminder);

    StudentReminderDto toDto(StudentReminder studentReminder);

    CreatedStudentReminder toCreatedDto(StudentReminder studentReminder);

    UpdatedStudentReminder toUpdatedDto(StudentReminder studentReminder);

    void updatingFromDto(UpdatingStudentReminder updatingStudentReminder,
                         @MappingTarget StudentReminder studentReminder);
}
