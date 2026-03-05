package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.tutorservice.dto.tutorSubject.*;
import org.example.tutorservice.entity.Subject;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.entity.TutorSubject;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.mapper.TutorSubjectMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.SubjectRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.example.tutorservice.repository.TutorSubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TutorSubjectServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private TutorSubjectMapper tutorSubjectMapper;
    @Mock
    private TutorSubjectRepository tutorSubjectRepository;
    @Mock
    private TutorProfileRepository tutorProfileRepository;

    @InjectMocks
    private TutorSubjectServiceImpl service;

    @Mock
    private Counter counter;

    @Captor
    private ArgumentCaptor<TutorSubject> tutorSubjectCaptor;

    private UUID userId;
    private UUID tutorProfileId;
    private UUID subjectId;
    private UUID tutorId;
    private UUID tutorSubjectId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tutorProfileId = UUID.randomUUID();
        subjectId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        tutorSubjectId = UUID.randomUUID();
    }

    @Test
    void create_dataIsValid_created() {
        //given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setId(tutorProfileId);
        tutorProfile.setUserId(userId);
        Subject subject = new Subject();
        subject.setId(subjectId);
        CreatingTutorSubject creating = new CreatingTutorSubject(
                subjectId,
                null,
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );
        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.of(tutorProfile));
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.of(subject));
        when(tutorSubjectRepository.existsByTutorIdAndSubjectId(tutorProfileId, subjectId)).thenReturn(false);
        TutorSubject mapped = new TutorSubject();
        when(tutorSubjectMapper.toEntity(creating)).thenReturn(mapped);
        CreatedTutorSubject createdDto = new CreatedTutorSubject(
                tutorSubjectId,
                tutorId,
                subjectId,
                null,
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(tutorSubjectMapper.toCreatedDto(any())).thenReturn(createdDto);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedTutorSubject result = service.create(userId, creating);

        //then
        assertThat(result).isEqualTo(createdDto);
        verify(tutorSubjectRepository).save(tutorSubjectCaptor.capture());
        TutorSubject saved = tutorSubjectCaptor.getValue();
        assertThat(saved.getTutor()).isEqualTo(tutorProfile);
        assertThat(saved.getSubject()).isEqualTo(subject);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void create_userNotExists_throwException() {
        //given
        CreatingTutorSubject creating = new CreatingTutorSubject(
                subjectId,
                "invaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildField" +
                        "invaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildFieldinvaildField",
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );
        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        //when / then
        assertThatThrownBy(() -> service.create(userId, creating))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(subjectRepository, tutorSubjectRepository, tutorSubjectMapper);
    }

    @Test
    void create_subjectNotFound_throwException() {
        //given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setId(UUID.randomUUID());
        tutorProfile.setUserId(userId);
        UUID subjectId = UUID.randomUUID();
        CreatingTutorSubject creating = new CreatingTutorSubject(
                subjectId,
                null,
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.of(tutorProfile));
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.empty());

        //when / then
        assertThatThrownBy(() -> service.create(userId, creating))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(tutorSubjectRepository, tutorSubjectMapper);
    }

    @Test
    void create_alreadyExists_throwException() {
        //given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setId(UUID.randomUUID());
        tutorProfile.setUserId(userId);
        UUID subjectId = UUID.randomUUID();
        CreatingTutorSubject creating = new CreatingTutorSubject(
                subjectId,
                null,
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );
        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.of(tutorProfile));
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.of(new Subject()));
        when(tutorSubjectRepository.existsByTutorIdAndSubjectId(tutorProfile.getId(), null))
                .thenReturn(true);

        //when / then
        assertThatThrownBy(() -> service.create(userId, creating))
                .isInstanceOf(BusinessException.class);
        verify(tutorSubjectRepository, never()).save(any());
    }
    @Test
    void update_validByOwner_updated() {
        //given
        UUID subjectNew = UUID.randomUUID();
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setId(tutorId);
        tutorProfile.setUserId(userId);
        Subject oldSub = new Subject();
        oldSub.setId(subjectId);
        Subject newSub = new Subject();
        newSub.setId(subjectNew);
        TutorSubject existing = new TutorSubject();
        existing.setId(tutorSubjectId);
        existing.setTutor(tutorProfile);
        existing.setSubject(oldSub);
        UpdatingTutorSubject updating = new UpdatingTutorSubject(
                subjectId,
                null,
                BigDecimal.valueOf(1600),
                "someNote",
                true
        );
        when(tutorSubjectRepository.findByIdWithSubjectAndTutor(tutorSubjectId)).thenReturn(Optional.of(existing));
        when(tutorSubjectMapper.toUpdatedDto(existing)).thenReturn(new UpdatedTutorSubject(
                tutorSubjectId,
                tutorId,
                subjectId,
                null,
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        ));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedTutorSubject updated = service.update(userId, false, tutorSubjectId, updating);

        //  then
        assertThat(updated.id()).isEqualTo(tutorSubjectId);
        verify(tutorSubjectRepository).save(existing);
    }

    @Test
    void update_notFound_throwException() {
        UUID id = UUID.randomUUID();
        when(tutorSubjectRepository.findByIdWithSubjectAndTutor(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(UUID.randomUUID(), false, id, mock(UpdatingTutorSubject.class)))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(subjectRepository);
    }

    @Test
    void update_accessDenied_throwException() {
        //given
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setId(UUID.randomUUID());
        tutorProfile.setUserId(UUID.randomUUID());
        TutorSubject existing = new TutorSubject();
        existing.setTutor(tutorProfile);
        UUID id = UUID.randomUUID();
        when(tutorSubjectRepository.findByIdWithSubjectAndTutor(id)).thenReturn(Optional.of(existing));

        //when / then
        assertThatThrownBy(() -> service
                .update(userId, false, id, mock(UpdatingTutorSubject.class)))
                .isInstanceOf(BusinessException.class);
        verify(tutorSubjectRepository, never()).save(any());
    }

    @Test
    void update_changeToExistingSubject_throwException() {
        //given
        UUID oldSubjectId = UUID.randomUUID();
        UUID newSubjectId = UUID.randomUUID();
        TutorProfile tutorProfile = new TutorProfile();
        tutorProfile.setId(tutorId);
        tutorProfile.setUserId(userId);
        Subject oldSub = new Subject();
        oldSub.setId(oldSubjectId);
        Subject newSub = new Subject();
        newSub.setId(newSubjectId);
        TutorSubject existing = new TutorSubject();
        existing.setId(UUID.randomUUID());
        existing.setTutor(tutorProfile);
        existing.setSubject(oldSub);
        when(tutorSubjectRepository.findByIdWithSubjectAndTutor(existing.getId())).thenReturn(Optional.of(existing));
        when(subjectRepository.findById(newSubjectId)).thenReturn(Optional.of(newSub));
        when(tutorSubjectRepository.existsByTutorIdAndSubjectId(tutorId, newSubjectId)).thenReturn(true);
        UpdatingTutorSubject updatingDto = new UpdatingTutorSubject(
                newSubjectId,
                null,
                BigDecimal.valueOf(1600),
                "SomeNote",
                true
        );

        //when / then
        assertThatThrownBy(() -> service
                .update(userId, false, existing.getId(), updatingDto))
                .isInstanceOf(BusinessException.class);
        verify(tutorSubjectRepository, never()).save(any());
    }

    @Test
    void findById_exists_returnsDto() {
        //given
        TutorSubject tutorSubject = new TutorSubject();
        tutorSubject.setId(tutorSubjectId);
        when(tutorSubjectRepository.findByIdWithSubjectAndTutor(tutorSubjectId)).thenReturn(Optional.of(tutorSubject));
        when(tutorSubjectMapper.toDto(tutorSubject)).thenReturn(new TutorSubjectDto(
                tutorSubjectId,
                tutorId,
                subjectId,
                null,
                BigDecimal.valueOf(1600),
                "someNote",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        ));

        //when
        TutorSubjectDto dto = service.findById(tutorSubjectId);

        // then
        assertThat(dto.id()).isEqualTo(tutorSubjectId);
    }

    @Test
    void findById_notFound_throwException() {
        //given
        when(tutorSubjectRepository.findByIdWithSubjectAndTutor(tutorSubjectId)).thenReturn(Optional.empty());

        //when / then
        assertThatThrownBy(() -> service.findById(tutorSubjectId))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void findAll_emptyPage_returnsEmpty() {
        //given
        Page<UUID> idsPage = new PageImpl<>(Collections.emptyList(), Pageable.ofSize(10), 0);
        when(tutorSubjectRepository.findIds(any(Pageable.class))).thenReturn(idsPage);

        //when
        Page<TutorSubjectDtos> page = service.findAll(Pageable.ofSize(10));

        //then
        assertThat(page.getContent()).isEmpty();
    }

    @Test
    void findAll_nonEmpty_returnsDtosOrdered() {
        //given
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        Page<UUID> idsPage = new PageImpl<>(List.of(id1, id2), Pageable.ofSize(10), 2);
        when(tutorSubjectRepository.findIds(any(Pageable.class))).thenReturn(idsPage);
        TutorSubject ts1 = new TutorSubject(); ts1.setId(id1);
        TutorSubject ts2 = new TutorSubject(); ts2.setId(id2);
        when(tutorSubjectRepository.findAllByIdInWithSubjectAndTutor(List.of(id1, id2))).thenReturn(List.of(ts2, ts1));
        when(tutorSubjectMapper.toDtos(ts1)).thenReturn(mock(TutorSubjectDtos.class));
        when(tutorSubjectMapper.toDtos(ts2)).thenReturn(mock(TutorSubjectDtos.class));

        //when
        Page<TutorSubjectDtos> page = service.findAll(Pageable.ofSize(10));

        //then
        assertThat(page.getContent()).hasSize(2);
    }

    @Test
    void softDelete_success_byOwner() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setUserId(userId);
        profile.setId(tutorId);
        TutorSubject ts = new TutorSubject();
        ts.setId(tutorSubjectId);
        ts.setTutor(profile);
        ts.setIsActive(true);
        when(tutorSubjectRepository.findByIdWithSubject(tutorSubjectId)).thenReturn(Optional.of(ts));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.softDeleteById(userId, false, tutorSubjectId);

        //then
        verify(tutorSubjectRepository).save(tutorSubjectCaptor.capture());
        TutorSubject saved = tutorSubjectCaptor.getValue();
        assertThat(saved.getIsActive()).isFalse();
        assertThat(saved.getUpdatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void softDelete_accessDenied_throwException() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setUserId(UUID.randomUUID());
        TutorSubject tutorSubject = new TutorSubject();
        tutorSubject.setId(UUID.randomUUID());
        tutorSubject.setTutor(profile);
        when(tutorSubjectRepository.findByIdWithSubject(any())).thenReturn(Optional.of(tutorSubject));

        //when / then
        assertThatThrownBy(() -> service.softDeleteById(userId, false, tutorSubject.getId()))
                .isInstanceOf(BusinessException.class);
        verify(tutorSubjectRepository, never()).save(any());
    }

    @Test
    void hardDelete_byAdmin_success() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setUserId(UUID.randomUUID());
        TutorSubject tutorSubject = new TutorSubject();
        tutorSubject.setId(UUID.randomUUID());
        tutorSubject.setTutor(profile);
        when(tutorSubjectRepository.findByIdWithSubject(tutorSubject.getId())).thenReturn(Optional.of(tutorSubject));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.hardDeleteById(userId, true, tutorSubject.getId());

        //then
        verify(tutorSubjectRepository).deleteById(tutorSubject.getId());
    }

    @Test
    void hardDelete_notFound_throwException() {
        //given
        when(tutorSubjectRepository.findByIdWithSubject(tutorSubjectId)).thenReturn(Optional.empty());

        //when / then
        assertThatThrownBy(() -> service.hardDeleteById(UUID.randomUUID(), true, tutorSubjectId))
                .isInstanceOf(BusinessException.class);
        verify(tutorSubjectRepository, never()).deleteById(any());
    }
}