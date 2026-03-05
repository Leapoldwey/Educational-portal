package org.example.authservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.authservice.dto.role.CreatingRole;
import org.example.authservice.dto.role.RoleDto;
import org.example.authservice.dto.role.UpdatingRole;
import org.example.authservice.entity.Role;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.mapper.RoleMapper;
import org.example.authservice.metrics.DynamicCounters;
import org.example.authservice.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

    @Mock
    private RoleMapper roleMapper;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private DynamicCounters counters;

    @InjectMocks
    private RoleServiceImpl roleService;

    @Test
    void create_newRole_saves() {
        // given
        CreatingRole creatingRole = new CreatingRole("ROLE_ADMIN");
        when(roleRepository.existsRoleByName(creatingRole.roleName())).thenReturn(false);
        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        roleService.create(creatingRole);

        // then
        verify(roleRepository).existsRoleByName(creatingRole.roleName());
        verify(roleRepository).save(captor.capture());
        Role saved = captor.getValue();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("ROLE_ADMIN");
    }

    @Test
    void create_roleAlreadyExist_throws() {
        // given
        CreatingRole cr = new CreatingRole("ROLE_STUDENT");
        when(roleRepository.existsRoleByName(cr.roleName())).thenReturn(true);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.create(cr));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_ALREADY_EXIST);
        assertThat(ex.getArgs()).contains(cr.roleName());
        verify(roleRepository, never()).save(any());
    }

    @Test
    void update_existing_updatesName() {
        // given
        UUID id = UUID.randomUUID();
        UpdatingRole updatingRole = new UpdatingRole("ROLE_UPDATED");
        when(roleRepository.existsById(id)).thenReturn(true);
        Role role = new Role();
        role.setId(id);
        role.setName("ROLE_OLD");
        when(roleRepository.findById(id)).thenReturn(Optional.of(role));
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        roleService.update(id, updatingRole);

        // then
        verify(roleRepository).existsById(id);
        verify(roleRepository).findById(id);
        verify(roleRepository).save(captor.capture());
        Role saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getName()).isEqualTo("ROLE_UPDATED");
    }

    @Test
    void update_roleNotExists_throws() {
        // given
        UUID id = UUID.randomUUID();
        UpdatingRole updatingRole = new UpdatingRole("ROLE_X");
        when(roleRepository.existsById(id)).thenReturn(false);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.update(id, updatingRole));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_NOT_FOUND);
        verify(roleRepository, never()).findById(any());
    }

    @Test
    void findById_existing_returnsDto() {
        // given
        UUID id = UUID.randomUUID();
        Role role = new Role();
        role.setId(id);
        role.setName("ROLE_TEST");
        when(roleRepository.findById(id)).thenReturn(Optional.of(role));
        RoleDto dto = new RoleDto(id, "ROLE_TEST");
        when(roleMapper.toDto(role)).thenReturn(dto);

        // when
        RoleDto result = roleService.findById(id);

        // then
        assertThat(result).isSameAs(dto);
        verify(roleRepository).findById(id);
        verify(roleMapper).toDto(role);
    }

    @Test
    void findById_notFound_throws() {
        // given
        UUID id = UUID.randomUUID();
        when(roleRepository.findById(id)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.findById(id));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_NOT_FOUND);
    }

    @Test
    void findAll_withPageable_mapsToDtoPage() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        Role r1 = new Role();
        r1.setId(UUID.randomUUID());
        r1.setName("A");
        Role r2 = new Role();
        r2.setId(UUID.randomUUID());
        r2.setName("B");
        Page<Role> rolesPage = new PageImpl<>(List.of(r1, r2), pageable, 2);
        when(roleRepository.findAll(pageable)).thenReturn(rolesPage);
        RoleDto d1 = new RoleDto(r1.getId(), "A");
        RoleDto d2 = new RoleDto(r2.getId(), "B");
        when(roleMapper.toDto(r1)).thenReturn(d1);
        when(roleMapper.toDto(r2)).thenReturn(d2);

        // when
        Page<RoleDto> dtoPage = roleService.findAll(pageable);

        // then
        assertThat(dtoPage).isNotNull();
        assertThat(dtoPage.getTotalElements()).isEqualTo(2);
        assertThat(dtoPage.getContent()).containsExactly(d1, d2);
        verify(roleRepository).findAll(pageable);
        verify(roleMapper).toDto(r1);
        verify(roleMapper).toDto(r2);
    }

    @Test
    void findAll_emptyPage_returnsEmptyPage() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Role> empty = new PageImpl<>(List.of(), pageable, 0);
        when(roleRepository.findAll(pageable)).thenReturn(empty);

        // when
        Page<RoleDto> dtoPage = roleService.findAll(pageable);

        // then
        assertThat(dtoPage).isNotNull();
        assertThat(dtoPage.getTotalElements()).isZero();
        assertThat(dtoPage.getContent()).isEmpty();
        verify(roleRepository).findAll(pageable);
        verifyNoInteractions(roleMapper);
    }

    @Test
    void delete_existing_deletes() {
        // given
        UUID id = UUID.randomUUID();
        when(roleRepository.existsById(id)).thenReturn(true);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        roleService.delete(id);

        // then
        verify(roleRepository).existsById(id);
        verify(roleRepository).deleteById(id);
    }

    @Test
    void delete_notFound_throws() {
        // given
        UUID id = UUID.randomUUID();
        when(roleRepository.existsById(id)).thenReturn(false);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.delete(id));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_NOT_FOUND);
        verify(roleRepository, never()).deleteById(any());
    }
}