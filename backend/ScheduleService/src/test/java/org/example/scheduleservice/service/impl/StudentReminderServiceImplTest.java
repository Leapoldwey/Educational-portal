package org.example.scheduleservice.service.impl;


import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.StudentDto;
import org.example.scheduleservice.dto.studentReminder.CreatedStudentReminder;
import org.example.scheduleservice.dto.studentReminder.CreatingStudentReminder;
import org.example.scheduleservice.entity.StudentReminder;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.mapper.StudentReminderMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.StudentReminderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentReminderServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private ProfileResolver profileResolver;
    @Mock
    private StudentReminderMapper studentReminderMapper;
    @Mock
    private StudentReminderRepository studentReminderRepository;
    @Mock
    private Counter counter;

    @InjectMocks
    private StudentReminderServiceImpl service;

    private UUID userId;
    private UUID studentId;
    private UUID studentReminderId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        studentReminderId = UUID.randomUUID();
        startTime = LocalDateTime.now();
        endTime = LocalDateTime.now().plusHours(1);
    }

    @Test
    void create_valid_savesAndReturnsCreated() {
        //given
        CreatingStudentReminder creating = new CreatingStudentReminder(
                startTime,
                endTime,
                "title",
                "someNote"
        );
        StudentReminder entity = new StudentReminder();
        when(profileResolver.getStudentByUser(userId)).thenReturn(Optional.of(new StudentDto(
                studentId, "name", "url"
        )));
        when(studentReminderMapper.toEntity(creating)).thenReturn(entity);
        when(studentReminderMapper.toCreatedDto(any()))
                .thenReturn(new CreatedStudentReminder(
                    studentReminderId,
                    studentId,
                    startTime,
                    endTime,
                        "title",
                        "someNote"
                ));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedStudentReminder res = service.create(userId, creating);

        //then
        assertNotNull(res);
        verify(studentReminderRepository).save(entity);
    }

    @Test
    void create_studentNotFound_throws() {
        //given
        CreatingStudentReminder creating = new CreatingStudentReminder(
                startTime,
                endTime,
                "title",
                "someNote"
        );
        when(profileResolver.getStudentByUser(userId)).thenReturn(Optional.empty());

        //then / then
        assertThrows(BusinessException.class, () -> service.create(userId, creating));
    }

    @Test
    void findById_notFound_throw() {
        when(studentReminderRepository.findById(studentReminderId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> service.findById(studentReminderId));
    }

    @Test
    void findAll_studentNotFound_throw() {
        when(profileResolver.getStudentByUser(userId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> service.findAllByStudentId(userId, PageRequest.of(0,10)));
    }

    @Test
    void deleteById_ownerMismatch_throws() {
        //given
        UUID differentStudentId = UUID.randomUUID();
        StudentReminder reminder = new StudentReminder();
        reminder.setId(studentReminderId);
        reminder.setStudentId(studentId);
        when(studentReminderRepository.findById(studentReminderId)).thenReturn(Optional.of(reminder));
        when(profileResolver.getStudentByUser(userId))
                .thenReturn(Optional.of(new StudentDto(differentStudentId, "name", "url")));

        //when /then
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.deleteById(studentReminderId, userId));
        assertEquals("you can't change it", exception.getMessage());
        verify(studentReminderRepository, never()).delete(any());
    }

}