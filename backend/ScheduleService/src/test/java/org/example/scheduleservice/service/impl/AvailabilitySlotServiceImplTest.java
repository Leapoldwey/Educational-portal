package org.example.scheduleservice.service.impl;

import org.example.scheduleservice.config.ProfileResolver;
import org.example.scheduleservice.dto.TutorDto;
import org.example.scheduleservice.dto.availability.*;
import org.example.scheduleservice.entity.AvailabilitySlot;
import org.example.scheduleservice.exception.BusinessException;
import org.example.scheduleservice.mapper.AvailabilitySlotMapper;
import org.example.scheduleservice.metrics.DynamicCounters;
import org.example.scheduleservice.repository.AvailabilitySlotRepository;
import org.example.scheduleservice.service.SlotInstanceGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.test.util.ReflectionTestUtils;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvailabilitySlotServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private ProfileResolver profileResolver;
    @Mock
    private SlotInstanceGenerator slotInstanceGenerator;
    @Mock
    private AvailabilitySlotMapper availabilitySlotMapper;
    @Mock
    private AvailabilitySlotRepository availabilitySlotRepository;
    @Mock
    private Counter counter;

    @InjectMocks
    private AvailabilitySlotImpl service;

    private final Executor syncExecutor = Runnable::run;
    private UUID userId;
    private UUID tutorId;
    private UUID availabilitySlotId;
    private LocalTime startTime;
    private LocalTime endTime;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "MATERIALIZE_DAYS", 7);
        ReflectionTestUtils.setField(service, "slotInstanceExecutor", syncExecutor);
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        availabilitySlotId = UUID.randomUUID();
        startTime = LocalTime.of(8, 0);
        endTime = LocalTime.of(9, 0);
    }

    @Test
    void create_dataIsValid_created() {
        //given
        CreatingAvailabilitySlot dto = new CreatingAvailabilitySlot(
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true
        );
        CreatedAvailabilitySlot created = new CreatedAvailabilitySlot(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true
        );
        AvailabilitySlot mapped = new AvailabilitySlot();
        mapped.setDayOfWeek(dto.dayOfWeek());
        mapped.setStartTime(dto.startTime());
        mapped.setEndTime(dto.endTime());
        when(profileResolver.getTutorByUser(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(availabilitySlotMapper.toEntity(dto)).thenReturn(mapped);
        when(availabilitySlotRepository.save(any())).thenReturn(mapped);
        doNothing().when(slotInstanceGenerator).generateOnCreate(any());
        when(availabilitySlotMapper.toCreatedDto(any())).thenReturn(created);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedAvailabilitySlot result = service.create(userId, dto);

        //then
        assertNotNull(result);
        verify(availabilitySlotRepository).save(argThat(s -> s.getTutorId().equals(tutorId)));
        verify(slotInstanceGenerator).generateOnCreate(any());
        verify(counters).counter(eq("schedule.service.availability-slot.processed_total"), any(Tags.class));}

    @Test
    void create_userNotExists_throwBusinessException() {
        //given
        CreatingAvailabilitySlot dto = new CreatingAvailabilitySlot(
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true
        );
        CreatedAvailabilitySlot created = new CreatedAvailabilitySlot(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true
        );
        when(profileResolver.getTutorByUser(userId)).thenReturn(Optional.empty());

        //when //then
        assertThrows(BusinessException.class, () -> service.create(userId, dto));
        verifyNoInteractions(availabilitySlotRepository, slotInstanceGenerator);
    }

    @Test
    void update_successful_updateAndAsyncRegenerate() {
        // given
        AvailabilitySlot existing = new AvailabilitySlot();
        existing.setId(availabilitySlotId);
        existing.setTutorId(tutorId);
        when(availabilitySlotRepository.findById(availabilitySlotId)).thenReturn(Optional.of(existing));
        when(profileResolver.getTutorByUser(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        UpdatingAvailabilitySlot dto  = new UpdatingAvailabilitySlot(
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true);
        doNothing().when(availabilitySlotMapper).updatingFromDto(dto, existing);
        when(availabilitySlotRepository.save(existing)).thenReturn(existing);
        when(availabilitySlotMapper.toUpdatedDto(existing)).thenReturn(new UpdatedAvailabilitySlot(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true
        ));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedAvailabilitySlot res = service.update(availabilitySlotId, userId, dto);

        //then
        assertNotNull(res);
        verify(availabilitySlotMapper).updatingFromDto(dto, existing);
        verify(availabilitySlotRepository).save(existing);
        verify(slotInstanceGenerator).regenerateOnUpdate(existing);
    }
    @Test
    void deleteById_whenConfirmedBookingsExists_throw() {
        //given
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setId(availabilitySlotId);
        slot.setTutorId(tutorId);
        when(availabilitySlotRepository.findById(availabilitySlotId)).thenReturn(Optional.of(slot));
        when(profileResolver.getTutorByUser(userId)).thenReturn(Optional.of(new TutorDto(tutorId, "name", "url")));
        when(availabilitySlotRepository.countConfirmedBookingsForAvailability(eq(availabilitySlotId), any(LocalDate.class))).thenReturn(2L);

        //when / then
        assertThrows(BusinessException.class, () -> service.deleteById(availabilitySlotId, userId));
        verify(availabilitySlotRepository, never()).deleteById(availabilitySlotId);
    }

    @Test
    void findById_found_returnsDto() {
        //given
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setId(availabilitySlotId);
        when(availabilitySlotRepository.findById(availabilitySlotId)).thenReturn(Optional.of(slot));
        when(availabilitySlotMapper.toDto(slot)).thenReturn(new AvailabilitySlotDto(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true
        ));

        //when
        AvailabilitySlotDto dto = service.findById(availabilitySlotId);

        //then
        assertNotNull(dto);
        assertEquals(availabilitySlotId, dto.id());
    }

    @Test
    void findAllByTutorId_mapsPage() {
        //given
        Pageable pageable = PageRequest.of(0, 10);
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setId(availabilitySlotId);
        Page<AvailabilitySlot> page = new PageImpl<>(List.of(slot), pageable, 1);
        when(availabilitySlotRepository.findAllByTutorId(tutorId, pageable)).thenReturn(page);
        when(availabilitySlotMapper.toDto(slot)).thenReturn(new AvailabilitySlotDto(
                availabilitySlotId,
                tutorId,
                DayOfWeek.FRIDAY,
                startTime,
                endTime,
                true
        ));

        //when
        Page<AvailabilitySlotDto> res = service.findAllByTutorId(tutorId, pageable);

        //then
        assertEquals(1, res.getTotalElements());
        assertEquals(slot.getId(), res.getContent().get(0).id());
    }
}