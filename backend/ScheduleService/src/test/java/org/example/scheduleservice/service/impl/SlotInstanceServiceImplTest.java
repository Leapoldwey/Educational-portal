package org.example.scheduleservice.service.impl;

import org.example.scheduleservice.dto.slotInstance.SlotInstanceDto;
import org.example.scheduleservice.entity.SlotInstance;
import org.example.scheduleservice.mapper.SlotInstanceMapper;
import org.example.scheduleservice.repository.SlotInstanceRepository;
import org.example.scheduleservice.service.SlotInstanceGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlotInstanceServiceImplTest {
    @Mock
    private SlotInstanceMapper slotInstanceMapper;
    @Mock
    private SlotInstanceGenerator slotInstanceGenerator;
    @Mock
    private SlotInstanceRepository slotInstanceRepository;

    @InjectMocks
    private SlotInstanceServiceImpl service;

    private UUID instanceId;
    private UUID bookingId;
    private UUID tutorId;
    private LocalDate from;
    private LocalDate to;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "MATERIALIZE_DAYS", 7);
        instanceId = UUID.randomUUID();
        bookingId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        from = LocalDate.now();
        to = from.plusDays(1);
    }

    @Test
    void claimSlotInstance_returnsTrueOnUpdated() {
        //given
        when(slotInstanceRepository.claimSlotInstance(instanceId, bookingId)).thenReturn(1);

        //when
        boolean result = service.claimSlotInstance(instanceId, bookingId);

        //then
        assertTrue(result);
    }

    @Test
    void claimSlotInstance_returnsFalseOnNotUpdated() {
        //given
        when(slotInstanceRepository.claimSlotInstance(instanceId, bookingId)).thenReturn(0);

        //when
        boolean result = service.claimSlotInstance(instanceId, bookingId);

        //then
        assertFalse(result);
    }

    @Test
    void findAvailableByTutorAndDateRange_whenEmpty_generateThenFetchAgain() {
        //given
        Pageable pageable = PageRequest.of(0, 10);
        when(slotInstanceRepository.findAvailableByTutorAndDateRange(eq(tutorId), any(), any(), eq(pageable)))
                .thenReturn(Page.empty())
                .thenReturn(new PageImpl<>(List.of(new SlotInstance()), pageable, 1));
        when(slotInstanceGenerator.generateForTutorIfNeeded(eq(tutorId), any(), any())).thenReturn(true);

        //when
        Page<SlotInstanceDto> result = service.findAvailableByTutorAndDateRange(tutorId, from, to, pageable);

        //then
        assertTrue(result.hasContent());

    }
}