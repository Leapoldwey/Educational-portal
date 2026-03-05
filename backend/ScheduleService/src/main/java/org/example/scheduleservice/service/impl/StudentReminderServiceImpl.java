package org.example.scheduleservice.service.impl;

import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.aop.Auditable;
import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.StudentDto;
import org.example.scheduleservice.dto.studentReminder.*;
import org.example.scheduleservice.entity.StudentReminder;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.example.scheduleservice.mapper.StudentReminderMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.StudentReminderRepository;
import org.example.scheduleservice.service.StudentReminderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudentReminderServiceImpl implements StudentReminderService {
    private final DynamicCounters counters;
    private final ProfileResolver profileResolver;
    private final StudentReminderMapper studentReminderMapper;
    private final StudentReminderRepository studentReminderRepository;

    @Override
    @Transactional
    @Auditable(action = "CREATED_STUDENT_REMINDER", entityType = "StudentReinder")
    public CreatedStudentReminder create(UUID userId, CreatingStudentReminder creatingStudentReminder) {
        UUID studentId = profileResolver.getStudentByUser(userId)
                .map(StudentDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND));

        StudentReminder studentReminder = studentReminderMapper.toEntity(creatingStudentReminder);
        studentReminder.setId(UUID.randomUUID());
        studentReminder.setStudentId(studentId);

        studentReminderRepository.save(studentReminder);

        counters.counter(
                "schedule.service.student-reminder.processed_total",
                Tags.of("entity", "student-reminder",
                        "operation", "created")
        ).increment();

        return studentReminderMapper.toCreatedDto(studentReminder);
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATED_STUDENT_REMINDER", entityType = "StudentReinder")
    public UpdatedStudentReminder update(UUID studentReminderId,
                                         UUID userId,
                                         UpdatingStudentReminder updatingStudentReminder) {
        StudentReminder studentReminder = findAndCheckOwner(studentReminderId, userId);

        studentReminderMapper.updatingFromDto(updatingStudentReminder, studentReminder);

        studentReminderRepository.save(studentReminder);

        counters.counter(
                "schedule.service.student-reminder.processed_total",
                Tags.of("entity", "student-reminder",
                        "operation", "updated")
        ).increment();

        return studentReminderMapper.toUpdatedDto(studentReminder);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentReminderDto findById(UUID id) {
        StudentReminder studentReminder = studentReminderRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_REMINDER_NOT_FOUND, id));

        return studentReminderMapper.toDto(studentReminder);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StudentReminderDto> findAllByStudentId(UUID userId, Pageable pageable) {
        UUID studentId = profileResolver.getStudentByUser(userId)
                .map(StudentDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND, userId));

        Page<StudentReminder> studentReminders = studentReminderRepository.findAllByStudentId(studentId, pageable);

        return studentReminders.map(studentReminderMapper::toDto);
    }

    @Override
    @Transactional
    @Auditable(action = "DELETED_STUDENT_REMINDER", entityType = "StudentReinder")
    public void deleteById(UUID studentReminderId, UUID userId) {
        StudentReminder studentReminder = findAndCheckOwner(studentReminderId, userId);

        studentReminderRepository.delete(studentReminder);

        counters.counter(
                "schedule.service.student-reminder.processed_total",
                Tags.of("entity", "student-reminder",
                        "operation", "deleted")
        ).increment();
    }

    private StudentReminder findAndCheckOwner(UUID studentReminderId, UUID userId) {
        UUID studentId = profileResolver.getStudentByUser(userId)
                .map(StudentDto::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_NOT_FOUND, userId));

        StudentReminder studentReminder = studentReminderRepository.findById(studentReminderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STUDENT_REMINDER_NOT_FOUND, studentReminderId));

        if (!studentReminder.getStudentId().equals(studentId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        return studentReminder;
    }
}
