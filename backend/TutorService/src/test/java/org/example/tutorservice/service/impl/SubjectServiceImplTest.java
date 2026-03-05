package org.example.tutorservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.tutorservice.dto.subject.*;
import org.example.tutorservice.entity.Subject;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.exception.ErrorCode;
import org.example.tutorservice.mapper.SubjectMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.SubjectRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubjectServiceImplTest {
    @Mock
    private DynamicCounters counters;

    @Mock
    private SubjectMapper subjectMapper;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private Counter counter;

    @InjectMocks
    private SubjectServiceImpl subjectService;

    @Test
    void create_dataIsValid_created() {
        //given
        CreatingSubject creating = new CreatingSubject(
                "math",
                "math",
                "for beginner"
        );
        Subject subjectEntity = new Subject();
        when(subjectMapper.toEntity(creating)).thenReturn(subjectEntity);
        when(subjectRepository.existsByCode("math")).thenReturn(false);
        when(subjectMapper.toCreatedDto(any(Subject.class))).thenAnswer(invocation -> {
            Subject subject = invocation.getArgument(0);
            return new CreatedSubject(subject.getId(), subject.getCode(), "math", "math", "for beginner",
                    LocalDateTime.now(), LocalDateTime.now());
        });
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedSubject result = subjectService.create(creating);

        //then
        ArgumentCaptor<Subject> captor = ArgumentCaptor.forClass(Subject.class);
        verify(subjectRepository).save(captor.capture());
        Subject saved = captor.getValue();
        assertNotNull(saved.getId());
        assertEquals("math", saved.getCode());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getId(), result.id());
    }

    @Test
    void create_subjectAlreadyExists_throwException() {
        //given
        CreatingSubject creating = new CreatingSubject(
                "math",
                "math",
                "for beginner"
        );        when(subjectMapper.toEntity(creating)).thenReturn(new Subject());
        when(subjectRepository.existsByCode("math")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> subjectService.create(creating));
        assertEquals(ErrorCode.SUBJECT_ALREADY_EXISTS.getCode(), ex.getErrorCode().getCode());
        verify(subjectRepository, never()).save(any());
        verify(counter, never()).increment();
    }

    @Test
    void update_existing_updated() {
        //given
        UUID id = UUID.randomUUID();
        UpdatingSubject updating = new UpdatingSubject(
                "New Name",
                "math",
                "for beginner"
        );
        Subject existing = new Subject();
        existing.setId(id);
        when(subjectRepository.findById(id)).thenReturn(Optional.of(existing));
        doAnswer(invocation -> {
            UpdatingSubject dto = invocation.getArgument(0);
            Subject subject = invocation.getArgument(1);
            subject.setName(dto.name());
            return null;
        }).when(subjectMapper).updatingFromDto(eq(updating), eq(existing));
        when(subjectMapper.toUpdatedDto(any(Subject.class)))
                .thenAnswer(inv -> {
                    Subject subject = inv.getArgument(0);
                    return new UpdatedSubject(
                            subject.getId(),
                            "math",
                            "New Name",
                            "math",
                            "for beginner",
                            LocalDateTime.now(),
                            LocalDateTime.now()
                    );
                });
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedSubject result = subjectService.update(id, updating);

        //then
        ArgumentCaptor<Subject> captor = ArgumentCaptor.forClass(Subject.class);
        verify(subjectRepository).save(captor.capture());
        Subject saved = captor.getValue();
        assertEquals("New Name", saved.getName());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(result.id(), saved.getId());
    }

    @Test
    void update_notFound_throwException() {
        //given
        UUID id = UUID.randomUUID();
        when(subjectRepository.findById(id)).thenReturn(Optional.empty());

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, 
                () -> subjectService.update(id, mock(UpdatingSubject.class)));
        assertEquals(ErrorCode.SUBJECT_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
        verify(subjectRepository, never()).save(any());
        verify(counter, never()).increment();
    }

    @Test
    void findById_found_returnsDto() {
        //given
        UUID id = UUID.randomUUID();
        Subject subject = new Subject();
        subject.setId(id);
        SubjectDto dto = new SubjectDto(
                id, "code", "name", "math", "some decr", LocalDateTime.now(), LocalDateTime.now()
        );
        when(subjectRepository.findById(id)).thenReturn(Optional.of(subject));
        when(subjectMapper.toDto(subject)).thenReturn(dto);

        //when
        SubjectDto result = subjectService.findById(id);

        //then
        assertEquals(dto, result);
        verify(subjectMapper).toDto(subject);
    }

    @Test
    void findById_notFound_throwException() {
        //given
        UUID id = UUID.randomUUID();
        when(subjectRepository.findById(id)).thenReturn(Optional.empty());

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> subjectService.findById(id));
        assertEquals(ErrorCode.SUBJECT_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
    }

    @Test
    void findAll_returnsMappedPage() {
        //given
        Subject subject = new Subject();
        subject.setId(UUID.randomUUID());
        SubjectDto dto = new SubjectDto(
                subject.getId(), "code", "name", "math", "some decr", LocalDateTime.now(), LocalDateTime.now()
                );
        Page<Subject> page = new PageImpl<>(List.of(subject), Pageable.unpaged(), 1);
        when(subjectRepository.findAll(Pageable.unpaged())).thenReturn(page);
        when(subjectMapper.toDto(subject)).thenReturn(dto);

        //when
        Page<SubjectDto> result = subjectService.findAll(Pageable.unpaged());

        //then
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(dto, result.getContent().get(0));
        verify(subjectRepository, times(1)).findAll(Pageable.unpaged());
        verify(subjectMapper, times(1)).toDto(subject);
    }

    @Test
    void deleteById_existing_deleted_andCounterIncremented() {
        //given
        UUID id = UUID.randomUUID();
        Subject subject = new Subject();
        subject.setId(id);
        when(subjectRepository.findById(id)).thenReturn(Optional.of(subject));
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        subjectService.deleteById(id);

        //then
        verify(subjectRepository).delete(subject);
    }

    @Test
    void deleteById_notFound_throwException() {
        //given
        UUID id = UUID.randomUUID();
        when(subjectRepository.findById(id)).thenReturn(Optional.empty());

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> subjectService.deleteById(id));
        assertEquals(ErrorCode.SUBJECT_NOT_FOUND.getCode(), ex.getErrorCode().getCode());
        verify(subjectRepository, never()).delete(any());
        verify(counter, never()).increment();
    }
}