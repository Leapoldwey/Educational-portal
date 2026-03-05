package org.example.scheduleservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.TutorDto;
import org.example.scheduleservice.dto.weeklyAvailability.CreatedWeeklyAvailability;
import org.example.scheduleservice.dto.weeklyAvailability.CreatingWeeklyAvailability;
import org.example.scheduleservice.dto.weeklyAvailability.UpdatingWeeklyAvailability;
import org.example.scheduleservice.dto.weeklyTimeSlot.UpdatingWeeklyTimeSlot;
import org.example.scheduleservice.entity.WeeklyAvailability;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.exception.ErrorCode;
import org.example.scheduleservice.mapper.WeeklyAvailabilityMapper;
import org.example.scheduleservice.mapper.WeeklyTimeSlotMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.WeeklyAvailabilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeeklyAvailabilityServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private ProfileResolver profileResolver;
    @Mock
    private WeeklyTimeSlotMapper weeklyTimeSlotMapper;
    @Mock
    private WeeklyAvailabilityMapper weeklyAvailabilityMapper;
    @Mock
    private WeeklyAvailabilityRepository weeklyAvailabilityRepository;
    @Mock
    private Counter counter;

    @InjectMocks
    private WeeklyAvailabilityServiceImpl service;

    private UUID userId;
    private UUID tutorId;
    private UUID weeklyAvailabilityId;


    @BeforeEach
    void initial() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        weeklyAvailabilityId = UUID.randomUUID();
    }

    @Test
    void upsert_valid_createsAndAssignsIds() {
        //given;
        CreatingWeeklyAvailability creating = new CreatingWeeklyAvailability(
                List.of()
        );
        WeeklyAvailability entity = new WeeklyAvailability();
        when(profileResolver.getTutorByUser(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(weeklyAvailabilityMapper.toEntity(creating)).thenReturn(entity);
        when(weeklyAvailabilityMapper.toCreatedDto(entity))
                .thenReturn(new CreatedWeeklyAvailability(
                        weeklyAvailabilityId,
                        tutorId,
                        List.of()
                ));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedWeeklyAvailability res = service.upsert(userId, creating);

        // then
        assertNotNull(res);
        assertEquals(tutorId, entity.getTutorId());
        verify(weeklyAvailabilityRepository).save(entity);
    }

    @Test
    void deleteById_accessDenied_whenTutorMismatch() {
        //given
        when(profileResolver.getTutorByUser(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        WeeklyAvailability weeklyAvailability = new WeeklyAvailability();
        weeklyAvailability.setId(weeklyAvailabilityId);
        weeklyAvailability.setTutorId(UUID.randomUUID());

        // when
        when(weeklyAvailabilityRepository.findById(weeklyAvailabilityId)).thenReturn(Optional.of(weeklyAvailability));

        //then
        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteById(weeklyAvailabilityId, userId));
        assertEquals(ErrorCode.ACCESS_DENIED, ex.getErrorCode());
    }

    @Test
    void upsert_tutorNotFound_throw() {
        //given
        when(profileResolver.getTutorByUser(userId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class,
                () -> service.upsert(userId, mock(CreatingWeeklyAvailability.class)));
    }

    @Test
    void update_notOwner_throw() {
        //given
        WeeklyAvailability availability = new WeeklyAvailability();
        availability.setId(weeklyAvailabilityId);
        availability.setTutorId(tutorId);
        availability.setTimeSlots(new ArrayList<>());
        when(weeklyAvailabilityRepository.findById(weeklyAvailabilityId)).thenReturn(Optional.of(availability));
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(UUID.randomUUID(), "name", "url")));

        //when / then
        assertThrows(BusinessException.class,
                () -> service.update(weeklyAvailabilityId, userId, new UpdatingWeeklyAvailability(
                        List.of()
                )));
    }

    @Test
    void updateTimeSlot_notFound_throw() {
        //given
        WeeklyAvailability availability = new WeeklyAvailability();
        availability.setId(weeklyAvailabilityId);
        availability.setTutorId(tutorId);
        availability.setTimeSlots(new ArrayList<>());
        when(weeklyAvailabilityRepository.findById(weeklyAvailabilityId))
                .thenReturn(Optional.of(availability));
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));

        //when / then
        assertThrows(BusinessException.class,
                () -> service.updateTimeSlot(weeklyAvailabilityId, UUID.randomUUID(),
                        userId,
                        new UpdatingWeeklyTimeSlot(null, DayOfWeek.MONDAY,
                                LocalTime.NOON,
                                LocalTime.MIDNIGHT)));
    }

    @Test
    void findById_notFound_throw() {
        //given
        when(weeklyAvailabilityRepository.findById(weeklyAvailabilityId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class,
                () -> service.findById(weeklyAvailabilityId));
    }

    @Test
    void findByTutorId_notFound_throw() {
        //given
        when(weeklyAvailabilityRepository.findByTutorId(tutorId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class,
                () -> service.findByTutorId(tutorId));
    }

    @Test
    void delete_notOwner_throw() {
        //given
        WeeklyAvailability availability = new WeeklyAvailability();
        availability.setId(weeklyAvailabilityId);
        availability.setTutorId(tutorId);
        availability.setTimeSlots(new ArrayList<>());
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(UUID.randomUUID(), "name", "url")));
        when(weeklyAvailabilityRepository.findById(weeklyAvailabilityId)).thenReturn(Optional.of(availability));

        //when / then
        assertThrows(BusinessException.class,
                () -> service.deleteById(weeklyAvailabilityId, userId));
    }

    @Test
    void delete_notFound_throw() {
        //given
        when(profileResolver.getTutorByUser(userId))
                .thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(weeklyAvailabilityRepository.findById(weeklyAvailabilityId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class,
                () -> service.deleteById(weeklyAvailabilityId, userId));
    }
}