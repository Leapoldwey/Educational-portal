package org.example.aggregatelogserivce.service.impl;

import org.example.aggregatelogserivce.dto.CentralAuditDto;
import org.example.aggregatelogserivce.entity.CentralAudit;
import org.example.aggregatelogserivce.exception.BusinessException;
import org.example.aggregatelogserivce.mapper.CentralAuditMapper;
import org.example.aggregatelogserivce.repository.CentralAuditRepository;
import org.example.core.audit.SavingAuditLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CentralLogServiceImplTest {

    @Mock
    private CentralAuditMapper mapper;

    @Mock
    private CentralAuditRepository repository;

    @InjectMocks
    private CentralLogServiceImpl service;

    @Test
    void saveLog_validData_returnSavedDto() {
        // given
        UUID auditId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        SavingAuditLog request = new SavingAuditLog(
                UUID.randomUUID(),
                auditId,
                actorId,
                "",
                "",
                LocalDateTime.now(),
                true
        );
        CentralAudit entity = new CentralAudit();
        CentralAuditDto dto = new CentralAuditDto(
                UUID.randomUUID(),
                auditId,
                actorId,
                "",
                "",
                LocalDateTime.now(),
                true
        );
        when(mapper.toEntity(request)).thenReturn(entity);
        when(mapper.toDto(entity)).thenReturn(dto);

        // when
        CentralAuditDto result = service.saveLog(request);

        // then
        assertThat(result).isEqualTo(dto);
        verify(mapper).toEntity(request);
        verify(repository).save(entity);
        verify(mapper).toDto(entity);
        verifyNoMoreInteractions(repository, mapper);
    }

    @Test
    void findById_exists_success() {
        // given
        UUID id = UUID.randomUUID();
        UUID auditId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        CentralAudit entity = new CentralAudit();
        CentralAuditDto dto = new CentralAuditDto(
                UUID.randomUUID(),
                auditId,
                actorId,
                "",
                "",
                LocalDateTime.now(),
                true
        );
        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(mapper.toDto(entity)).thenReturn(dto);

        // when
        CentralAuditDto result = service.findById(id);

        // then
        assertThat(result).isEqualTo(dto);
        verify(repository).findById(id);
        verify(mapper).toDto(entity);
        verifyNoMoreInteractions(repository, mapper);
    }

    @Test
    void findById_notExists_returnThrows() {
        // given
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        // when / then
        assertThrows(BusinessException.class, () -> service.findById(id));
        verify(repository).findById(id);
        verify(mapper, never()).toDto(any());
    }

    @Test
    void findAll_success() {
        // given
        UUID auditId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        CentralAudit entity1 = new CentralAudit();
        CentralAudit entity2 = new CentralAudit();
        CentralAuditDto dto1 = new CentralAuditDto(
                UUID.randomUUID(),
                auditId,
                actorId,
                "",
                "",
                LocalDateTime.now(),
                true
        );
        CentralAuditDto dto2 = new CentralAuditDto(
                UUID.randomUUID(),
                auditId,
                actorId,
                "",
                "",
                LocalDateTime.now(),
                true
        );
        Page<CentralAudit> entityPage =
                new PageImpl<>(List.of(entity1, entity2));
        when(repository.findAll(pageable)).thenReturn(entityPage);
        when(mapper.toDto(entity1)).thenReturn(dto1);
        when(mapper.toDto(entity2)).thenReturn(dto2);

        // when
        Page<CentralAuditDto> result = service.findAll(pageable);

        // then
        assertThat(result.getContent())
                .containsExactly(dto1, dto2);
        verify(repository).findAll(pageable);
        verify(mapper).toDto(entity1);
        verify(mapper).toDto(entity2);
        verifyNoMoreInteractions(repository, mapper);
    }

    @Test
    void findAll_emptyPage() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(repository.findAll(pageable))
                .thenReturn(Page.empty());

        // when
        Page<CentralAuditDto> result = service.findAll(pageable);

        // then
        assertThat(result).isEmpty();
        verify(repository).findAll(pageable);
        verifyNoMoreInteractions(repository);
    }
}