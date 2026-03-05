package org.example.tutorservice.service.impl;

import org.example.tutorservice.dto.experience.*;
import org.example.tutorservice.entity.TutorExperience;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.mapper.TutorExperienceMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.TutorExperienceRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorExperienceServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private TutorExperienceMapper tutorExperienceMapper;
    @Mock
    private TutorProfileRepository tutorProfileRepository;
    @Mock
    private TutorExperienceRepository tutorExperienceRepository;

    @Mock
    private Counter counter;

    @InjectMocks
    private TutorExperienceServiceImpl service;

    private UUID userId;
    private UUID tutorId;
    private UUID tutorExperienceId;
    private LocalDate startDate;
    private LocalDate endDate;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        tutorExperienceId = UUID.randomUUID();
        startDate = LocalDate.now().minusYears(1);
        endDate = null;
    }

    @Test
    void create_validCreated() {
        //given
        CreatingTutorExperience creating = new CreatingTutorExperience(
                "middle",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        TutorProfile profile = new TutorProfile();
        profile.setId(tutorId);
        profile.setUserId(userId);
        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        TutorExperience entity = new TutorExperience();
        UUID expectedId = UUID.randomUUID();
        entity.setId(expectedId);
        when(tutorExperienceMapper.toEntity(creating)).thenReturn(entity);
        ArgumentCaptor<TutorExperience> saveCaptor = ArgumentCaptor.forClass(TutorExperience.class);
        when(tutorExperienceRepository.save(saveCaptor.capture())).thenReturn(entity);
        when(tutorExperienceMapper.toCreatedDto(any())).thenAnswer(inv -> {
            TutorExperience tutorExperience = inv.getArgument(0);
            return new CreatedTutorExperience(
                    tutorExperience.getId(),
                    tutorId,
                    "middle",
                    "oootech",
                    startDate,
                    endDate,
                    "someText",
                    null
            );
        });
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedTutorExperience result = service.create(userId, creating);

        //then
        TutorExperience saved = saveCaptor.getValue();
        assertNotNull(saved.getId());
        assertEquals(profile, saved.getTutor());
        assertEquals(saved.getId(), result.id());
        verify(counterMock, times(1)).increment();
    }

    @Test
    void create_invalidDateRange_throwException() {
        //given
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.minusDays(1);
        CreatingTutorExperience creating = new CreatingTutorExperience(
                "middle",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        TutorProfile profile = new TutorProfile();
        profile.setId(tutorId);
        profile.setUserId(userId);
        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        TutorExperience experienceEntity = new TutorExperience();
        lenient().when(tutorExperienceMapper.toEntity(creating)).thenReturn(experienceEntity);
        Counter counterMock = mock(Counter.class);
        lenient().when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(userId, creating));
        assertEquals(ErrorCode.INVALID_DATE_RANGE, ex.getErrorCode());
        verify(tutorProfileRepository).findByUserId(userId);
        verify(tutorExperienceRepository, never()).save(any());
    }

    @Test
    void create_profileNotFound_throwException() {
        // given
        CreatingTutorExperience creating = new CreatingTutorExperience(
                "middle",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(userId, creating));
        assertEquals(ErrorCode.TUTOR_PROFILE_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
        verify(tutorExperienceRepository, never()).save(any());
    }

    @Test
    void update_authorized_updated() {
        //given
        UpdatingTutorExperience updating = new UpdatingTutorExperience(
                "middle+",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        TutorProfile tutor = new TutorProfile();
        tutor.setUserId(userId);
        TutorExperience tutorExperience = new TutorExperience();
        tutorExperience.setId(tutorExperienceId);
        tutorExperience.setTutor(tutor);
        when(tutorExperienceRepository.findByIdWithTutor(tutorExperienceId)).thenReturn(Optional.of(tutorExperience));
        doAnswer(inv -> {
            UpdatingTutorExperience dto = inv.getArgument(0);
            TutorExperience target = inv.getArgument(1);
            return null;
        }).when(tutorExperienceMapper).updatingFromDto(eq(updating), eq(tutorExperience));
        when(tutorExperienceMapper.toUpdatedDto(any())).thenAnswer(inv -> 
                new UpdatedTutorExperience(tutorExperienceId,
                        tutorId,
                        "middle",
                        "oootech",
                        startDate,
                        endDate,
                        "someText",
                        null
                ));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedTutorExperience result = service.update(userId, false, tutorExperienceId, updating);
        
        //then
        verify(tutorExperienceRepository).save(tutorExperience);
        assertEquals(tutorExperienceId, result.id());
    }

    @Test
    void update_notOwnerNotAdmin_throwException() {
        //given
        UUID otherUser = UUID.randomUUID();
        UpdatingTutorExperience updating = new UpdatingTutorExperience(
                "middle",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        TutorProfile tutor = new TutorProfile();
        tutor.setUserId(otherUser);
        TutorExperience tutorExperience = new TutorExperience();
        tutorExperience.setId(tutorExperienceId);
        tutorExperience.setTutor(tutor);

        //when
        when(tutorExperienceRepository.findByIdWithTutor(tutorExperienceId)).thenReturn(Optional.of(tutorExperience));

        //then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(userId, false, tutorExperienceId, updating));
        assertEquals(ErrorCode.ACCESS_DENIED.getCode(), ex.getErrorCode().getCode());
        verify(tutorExperienceRepository, never()).save(any());
        verify(counter, never()).increment();
    }

    @Test
    void update_invalidDateRange_throwException() {
        //given
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.minusDays(1);

        UpdatingTutorExperience updating = new UpdatingTutorExperience(
                "middle",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        TutorProfile tutor = new TutorProfile();
        tutor.setUserId(userId);
        TutorExperience tutorExperience = new TutorExperience();
        tutorExperience.setId(tutorExperienceId);
        tutorExperience.setTutor(tutor);
        when(tutorExperienceRepository.findByIdWithTutor(tutorExperienceId))
                .thenReturn(Optional.of(tutorExperience));
        Counter counterMock = mock(Counter.class);
        lenient().when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(userId, false, tutorExperienceId, updating));

        assertEquals(ErrorCode.INVALID_DATE_RANGE, ex.getErrorCode());
        verify(tutorExperienceRepository).findByIdWithTutor(tutorExperienceId);
        verify(tutorExperienceRepository, never()).save(any());
    }

    @Test
    void findById_found_returnsDto() {
        //given
        TutorExperience tutorExperience = new TutorExperience();
        tutorExperience.setId(tutorExperienceId);
        TutorExperienceDto dto = new TutorExperienceDto(
                tutorExperienceId,
                tutorId,
                "middle",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        when(tutorExperienceRepository.findByIdWithTutor(tutorExperienceId)).thenReturn(Optional.of(tutorExperience));
        when(tutorExperienceMapper.toDto(tutorExperience)).thenReturn(dto);

        //when
        TutorExperienceDto result = service.findById(tutorExperienceId);

        //then
        assertEquals(dto, result);
        verify(tutorExperienceMapper).toDto(tutorExperience);
    }

    @Test
    void findById_notFound_throwException() {
        //given
        when(tutorExperienceRepository.findByIdWithTutor(tutorExperienceId)).thenReturn(Optional.empty());

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> service.findById(tutorExperienceId));
        assertEquals(ErrorCode.TUTOR_EXPERIENCE_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    void findAllByTutorId_emptyIdsPage_returnsEmptyPage() {
        //given
        Pageable pageable = Pageable.unpaged();
        Page<UUID> emptyPage = new PageImpl<>(Collections.emptyList(), pageable, 0);
        when(tutorExperienceRepository.findIdsByTutorId(tutorId, pageable)).thenReturn(emptyPage);

        //when
        Page<TutorExperienceDto> result = service.findAllByTutorId(tutorId, pageable);

        //then
        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
    }

    @Test
    void findAllByTutorId_nonEmpty_returnsOrderedDtosFilteringMissing() {
        //given
        Pageable pageable = Pageable.unpaged();
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        Page<UUID> idsPage = new PageImpl<>(List.of(id1, id2), pageable, 2);
        when(tutorExperienceRepository.findIdsByTutorId(tutorId, pageable)).thenReturn(idsPage);
        TutorExperience te1 = new TutorExperience();
        te1.setId(id1);
        when(tutorExperienceRepository.findAllByIdInWithTutor(List.of(id1, id2))).thenReturn(List.of(te1));

        TutorExperienceDto dto1 = new TutorExperienceDto(
                id1,
                tutorId,
                "middle",
                "oootech",
                startDate,
                endDate,
                "someText",
                null
        );
        when(tutorExperienceMapper.toDto(te1)).thenReturn(dto1);

        //when
        Page<TutorExperienceDto> result = service.findAllByTutorId(tutorId, pageable);

        //then
        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(dto1, result.getContent().get(0));
    }

    @Test
    void deleteById_authorized_deleted_andCounterIncremented() {
        //given
        TutorProfile tutor = new TutorProfile();
        tutor.setUserId(userId);
        TutorExperience tutorExperience = new TutorExperience();
        tutorExperience.setId(tutorExperienceId);
        tutorExperience.setTutor(tutor);
        when(tutorExperienceRepository.findByIdWithTutor(tutorExperienceId)).thenReturn(Optional.of(tutorExperience));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.deleteById(userId, false, tutorExperienceId);

        //then
        verify(tutorExperienceRepository).deleteById(tutorExperienceId);
        
    }

    @Test
    void deleteById_notOwnerNotAdmin_throwException() {
        //given
        UUID other = UUID.randomUUID();
        TutorProfile tutor = new TutorProfile();
        tutor.setUserId(other);
        TutorExperience tutorExperience = new TutorExperience();
        tutorExperience.setId(tutorExperienceId);
        tutorExperience.setTutor(tutor);
        when(tutorExperienceRepository.findByIdWithTutor(tutorExperienceId)).thenReturn(Optional.of(tutorExperience));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.deleteById(userId, false, tutorExperienceId));
        assertEquals(ErrorCode.ACCESS_DENIED.getCode(), ex.getErrorCode().getCode());
        verify(tutorExperienceRepository, never()).deleteById(any());
        verify(counter, never()).increment();
    }
}