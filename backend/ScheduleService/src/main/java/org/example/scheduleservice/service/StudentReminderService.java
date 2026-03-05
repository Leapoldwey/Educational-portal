package org.example.scheduleservice.service;

import org.example.scheduleservice.dto.studentReminder.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface StudentReminderService {
    CreatedStudentReminder create(UUID userId, CreatingStudentReminder creatingStudentReminder);

    UpdatedStudentReminder update(UUID studentReminderId, UUID userId, UpdatingStudentReminder updatingStudentReminder);

    StudentReminderDto findById(UUID id);

    Page<StudentReminderDto> findAllByStudentId(UUID userId, Pageable pageable);

    void deleteById(UUID id, UUID userId);
}

