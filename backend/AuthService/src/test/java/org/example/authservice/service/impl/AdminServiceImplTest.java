package org.example.authservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.authservice.dto.token.TokenCreationResult;
import org.example.authservice.entity.Role;
import org.example.authservice.entity.User;
import org.example.authservice.enums.Status;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.metrics.DynamicCounters;
import org.example.authservice.repository.RoleRepository;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.service.OutboxPublisher;
import org.example.authservice.service.RefreshTokenService;
import org.example.authservice.service.UserTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private OutboxPublisher outboxPublisher;
    @Mock
    private UserTokenService userTokenService;
    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AdminServiceImpl adminService;

    @Mock
    private Counter counterMock;

    @Test
    void changeRoles_cannotChangeSuperadmin_throws() {
        // given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Set<String> roles = Set.of("ROLE_STUDENT", "ROLE_SUPERADMIN");

        // when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.changeRoles(operatorId, targetId, roles));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_ROLE_SUPERADMIN);
    }

    @Test
    void changeRoles_cannotChangeOwnRoles_throws() {
        // given
        UUID id = UUID.randomUUID();

        // when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.changeRoles(id, id, Set.of("ROLE_A")));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_OWN_ROLES);
    }

    @Test
    void changeRoles_missingRole_throwsRoleNotFound() {
        // given
        UUID operatorId = UUID.randomUUID(); 
        UUID targetId = UUID.randomUUID();
        User operator = new User(); 
        operator.setId(operatorId); 
        operator.setRoles(new HashSet<>());
        User targetUser = new User(); 
        targetUser.setId(targetId); 
        targetUser.setRoles(new HashSet<>());
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        Set<String> desired = Set.of("ROLE_X", "ROLE_Y");
        when(roleRepository.findByNameIn(desired)).thenReturn(Set.of(new Role(UUID.randomUUID(), "ROLE_X")));

        // when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.changeRoles(operatorId, targetId, desired));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_NOT_FOUND);
        assertThat(ex.getArgs()).isNotEmpty();
    }

    @Test
    void changeRoles_cannotChangeAdminWithoutSuper_throws() {
        // given
        UUID operatorId = UUID.randomUUID(); 
        UUID targetId = UUID.randomUUID();
        Role roleAdmin = new Role(UUID.randomUUID(), "ROLE_ADMIN");
        Role roleStudent = new Role(UUID.randomUUID(), "ROLE_STUDENT");
        User operator = new User(); 
        operator.setId(operatorId); 
        operator.setRoles(new HashSet<>());
        User targetUser = new User(); 
        targetUser.setId(targetId); 
        targetUser.setRoles(new HashSet<>(Set.of(roleStudent)));
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        Set<String> desired = Set.of("ROLE_ADMIN");
        when(roleRepository.findByNameIn(desired)).thenReturn(Set.of(roleAdmin));

        // when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.changeRoles(operatorId, targetId, desired));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_ROLE_ADMIN_WITHOUT_SUPER);
    }

    @Test
    void changeRoles_success_changesRolessavesAndRevokesTokensandIncrementsCounter() {
        // given
        UUID operatorId = UUID.randomUUID(); 
        UUID targetId = UUID.randomUUID();
        Role roleAdmin = new Role(UUID.randomUUID(), "ROLE_ADMIN");
        Role roleStudent = new Role(UUID.randomUUID(), "ROLE_STUDENT");
        Role roleSuperadmin = new Role(UUID.randomUUID(), "ROLE_SUPERADMIN");
        User operator = new User(); 
        operator.setId(operatorId); 
        operator.setRoles(new HashSet<>(Set.of(roleSuperadmin)));
        User targetUser = new User(); 
        targetUser.setId(targetId); 
        targetUser.setRoles(new HashSet<>(Set.of(roleStudent)));
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        Set<String> desired = Set.of("ROLE_ADMIN", "ROLE_STUDENT");
        when(roleRepository.findByNameIn(desired)).thenReturn(Set.of(roleAdmin, roleStudent));
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        adminService.changeRoles(operatorId, targetId, desired);

        // then
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        Set<String> names = saved.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        assertThat(names).containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_STUDENT");
        verify(counterMock).increment();
        verify(refreshTokenService).revokeAllForUser(targetId);
    }

    @Test
    void grantRole_cannotGrantSuperadmin_throws() {
        // given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();

        // when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.grantRole(operatorId, targetId, "ROLE_SUPERADMIN"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_ROLE_SUPERADMIN);
    }

    @Test
    void grantRole_cannotGrantOwnRoles_throws() {
        //given
        UUID id = UUID.randomUUID();
        
        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.grantRole(id, id, "ROLE_X"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_OWN_ROLES);
    }

    @Test
    void grantRole_roleNotFound_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(new User()));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(new User()));
        when(roleRepository.findByName("ROLE_X")).thenReturn(Optional.empty());

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.grantRole(operatorId, targetId, "ROLE_X"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_NOT_FOUND);
    }

    @Test
    void grantRole_cannotGrantAdminWithoutSuper_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        User operator = new User();
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>()); 
        Role roleAdmin = new Role(UUID.randomUUID(), "ROLE_ADMIN");
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>());
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        when(roleRepository.findByName("ROLE_ADMIN")).thenReturn(Optional.of(roleAdmin));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.grantRole(operatorId, targetId, "ROLE_ADMIN"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_ROLE_ADMIN_WITHOUT_SUPER);
    }

    @Test
    void grantRole_alreadyHasRole_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Role roleAdmin = new Role(UUID.randomUUID(), "ROLE_A");
        User operator = new User(); 
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(roleAdmin)));
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>(Set.of(roleAdmin)));
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        when(roleRepository.findByName("ROLE_A")).thenReturn(Optional.of(roleAdmin));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.grantRole(operatorId, targetId, "ROLE_A"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_ALREADY_EXIST);
    }

    @Test
    void grantRole_success_addsRoleSavesAndRevokesandIncrementsCounter() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Role roleSuperadmin = new Role(UUID.randomUUID(), "ROLE_SUPERADMIN");
        Role roleNew = new Role(UUID.randomUUID(), "ROLE_NEW");
        User operator = new User(); 
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(roleSuperadmin)));
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>());
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        when(roleRepository.findByName("ROLE_NEW")).thenReturn(Optional.of(roleNew));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        adminService.grantRole(operatorId, targetId, "ROLE_NEW");

        //then
        verify(userRepository).save(argThat(user -> user.getRoles().stream().anyMatch(r -> "ROLE_NEW".equals(r.getName()))));
        verify(counterMock).increment();
        verify(refreshTokenService).revokeAllForUser(targetId);
    }

    @Test
    void revokeRole_cannotRevokeSuperadmin_throws() {
        //given
        UUID operatorId = UUID.randomUUID(); 
        UUID targetId = UUID.randomUUID();
        
        //when /then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.revokeRole(operatorId, targetId, "ROLE_SUPERADMIN"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_ROLE_SUPERADMIN);
    }

    @Test
    void revokeRole_cannotRevokeOwnRoles_throws() {
        //given
        UUID id = UUID.randomUUID();
        
        //when /then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.revokeRole(id, id, "ROLE_X"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_OWN_ROLES);
    }

    @Test
    void revokeRole_cannotRevokeAdminWithoutSuper_throws() {
        UUID operatorId = UUID.randomUUID(); 
        UUID targetId = UUID.randomUUID();
        Role admin = new Role(UUID.randomUUID(), "ROLE_ADMIN");
        User operator = new User();
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>());
        User targetUser = new User();
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>(Set.of(admin)));
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));

        //when /then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.revokeRole(operatorId, targetId, "ROLE_ADMIN"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_CHANGE_ROLE_ADMIN_WITHOUT_SUPER);
    }

    @Test
    void revokeRole_roleNotFoundOnTarget_throwsCouldntDeleteRole() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        User operator = new User();
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        User targetUser = new User();
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_A"))));
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));

        //when then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.revokeRole(operatorId, targetId, "ROLE_B"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.COULDNT_DELETE_ROLE);
    }

    @Test
    void revokeRole_success_removesRoleSavesAndRevokesAndIncrementsCounter() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Role admin = new Role(UUID.randomUUID(), "ROLE_ADMIN");
        User operator = new User();
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        User targetUser = new User();
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>(Set.of(admin, new Role(UUID.randomUUID(), "ROLE_X"))));
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        adminService.revokeRole(operatorId, targetId, "ROLE_ADMIN");

        //then
        verify(userRepository).save(argThat(user -> user.getRoles().stream().noneMatch(r -> "ROLE_ADMIN".equals(r.getName()))));
        verify(counterMock).increment();
        verify(refreshTokenService).revokeAllForUser(targetId);
    }

    @Test
    void transferSuperAdmin_operatorNotSuper_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        User operator = new User();
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>());
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>());
        targetUser.setStatus(Status.ACTIVE);
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));

        //when /then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.transferSuperAdmin(operatorId, targetId));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ERROR_FOR_TRANSFER_ROLE_SUPERADMIN);
    }

    @Test
    void transferSuperAdmin_targetAlreadySuper_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        User operator = new User();
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        targetUser.setStatus(Status.ACTIVE);
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.transferSuperAdmin(operatorId, targetId));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_TRANSFER_OWN_ROLE_SUPERADMIN);
    }

    @Test
    void transferSuperAdmin_targetNotActive_throws() {
        //given
        UUID operatorId = UUID.randomUUID(), targetId = UUID.randomUUID();
        User operator = new User(); 
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>()); targetUser.setStatus(Status.UNVERIFIED);
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));

        //when /then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.transferSuperAdmin(operatorId, targetId));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_ACTIVE);
    }

    @Test
    void transferSuperAdmin_roleNotFound_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        User operator = new User(); 
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>()); targetUser.setStatus(Status.ACTIVE);
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        when(roleRepository.findByName("ROLE_SUPERADMIN")).thenReturn(Optional.empty());

        //when /then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.transferSuperAdmin(operatorId, targetId));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_NOT_FOUND);
    }

    @Test
    void transferSuperAdmin_success_createsTokensandPublishesOutbox() {
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        User operator = new User();
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setRoles(new HashSet<>()); targetUser.setStatus(Status.ACTIVE);
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        when(roleRepository.findByName("ROLE_SUPERADMIN"))
                .thenReturn(Optional.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN")));
        TokenCreationResult token = mock(TokenCreationResult.class);
        when(userTokenService.createToken(eq(operatorId), eq("TRANSFER_SUPERADMIN"), anyMap(), any(Duration.class)))
                .thenReturn(mock(TokenCreationResult.class));
        when(userTokenService.createToken(eq(targetId), eq("TRANSFER_SUPERADMIN"), anyMap(), any(Duration.class)))
                .thenReturn(token);

        // when
        adminService.transferSuperAdmin(operatorId, targetId);

        // then
        verify(userTokenService, times(2))
                .createToken(any(), eq("TRANSFER_SUPERADMIN"), anyMap(), any(Duration.class));
        verify(outboxPublisher)
                .publishTokenEvent(eq(token), eq(targetId), isNull(), eq("TRANSFER_SUPERADMIN"), eq("TRANSFER_SUPERADMIN"), eq("auth.transfer"));
    }
    
    @Test
    void confirmTransferSuperAdmin_success_switchesRoles_savesAndRevokes() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Role roleSuperadmin = new Role(UUID.randomUUID(), "ROLE_SUPERADMIN");
        User operator = new User(); 
        operator.setId(operatorId);
        operator.setRoles(new HashSet<>(Set.of(roleSuperadmin, new Role(UUID.randomUUID(), "ROLE_A"))));
        User targetUser = new User(); 
        targetUser.setId(targetId);
        targetUser.setStatus(Status.ACTIVE);
        targetUser.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_B"))));
        when(userRepository.findById(operatorId)).thenReturn(Optional.of(operator));
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetUser));
        when(roleRepository.findByName("ROLE_SUPERADMIN")).thenReturn(Optional.of(roleSuperadmin));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        adminService.confirmTransferSuperAdmin(operatorId, targetId);

        // then
        verify(userRepository)
                .save(argThat(user -> 
                        user.getId().equals(operatorId) && 
                                user.getRoles().stream().noneMatch(r -> "ROLE_SUPERADMIN".equals(r.getName()))));
        verify(userRepository)
                .save(argThat(user -> 
                        user.getId().equals(targetId) && 
                                user.getRoles().stream().anyMatch(r -> "ROLE_SUPERADMIN".equals(r.getName()))));
        verify(refreshTokenService).revokeAllForUser(operatorId);
        verify(refreshTokenService).revokeAllForUser(targetId);
        verify(counterMock).increment();
    }

    @Test
    void enableUser_notFound_throws() {
        //given
        UUID operatorId = UUID.randomUUID(), userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        //when / then
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.enableUser(operatorId, userId));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void enableUser_alreadyActive_doesNothing() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User(); 
        user.setId(userId);
        user.setStatus(Status.ACTIVE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        //when
        adminService.enableUser(operatorId, userId);

        //then
        verify(userRepository, never()).save(any());
        verify(outboxPublisher, never()).publishEnableUserEvent(any(), any(), any());
    }

    @Test
    void enableUser_success_setsActiveSavesAndPublishes() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setStatus(Status.UNVERIFIED); 
        user.setEmail("a@mail.ru");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        adminService.enableUser(operatorId, userId);

        //then
        verify(userRepository).save(argThat(u -> user.getStatus() == Status.ACTIVE));
        verify(outboxPublisher).publishEnableUserEvent(eq(userId), eq("a@mail.ru"), any(LocalDateTime.class));
        verify(counterMock).increment();
    }

    @Test
    void disableUser_cannotDisableYourself_throws() {
        //given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> adminService.disableUser(id, id));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_DISABLE_YOURSELF);
    }

    @Test
    void disableUser_cannotDisableSuper_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User operator = new User();
        operator.setId(operatorId);
        User targetId = new User();
        targetId.setId(userId);
        targetId.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetId));
        
        // when /then
        BusinessException ex = assertThrows(BusinessException.class, () -> adminService.disableUser(operatorId, userId));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_DISABLE_USER_WITH_ROLE_SUPERADMIN);
    }

    @Test
    void disableUser_success_setsDisabledSavesAndRevokes() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User targetId = new User();
        targetId.setId(userId);
        targetId.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_A"))));
        targetId.setStatus(Status.ACTIVE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetId));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        adminService.disableUser(operatorId, userId);

        //then
        verify(userRepository).save(argThat(user -> user.getStatus() == Status.DISABLED));
        verify(refreshTokenService).revokeAllForUser(userId);
        verify(counterMock).increment();
    }

    @Test
    void softDeleteUser_cannotDeleteYourself_throws() {
        //given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> adminService.softDeleteUser(id, id));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_DELETE_YOURSELF);
    }

    @Test
    void softDeleteUser_cannotDeleteSuper_throws() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User targetId = new User();
        targetId.setId(userId);
        targetId.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_SUPERADMIN"))));
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetId));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> adminService.softDeleteUser(operatorId, userId));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_DELETE_USER_WITH_ROLE_SUPERADMIN);
    }

    @Test
    void softDeleteUser_success_marksDeletedAndResetsSensitiveDataAndRevokes() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User targetId = new User();
        targetId.setId(userId);
        targetId.setStatus(Status.ACTIVE);
        targetId.setEmail("a@mail.ru");
        targetId.setPassword("password");
        targetId.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_A"))));
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetId));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        adminService.softDeleteUser(operatorId, userId);

        //then
        verify(userRepository).save(argThat(user ->
                user.getStatus() == Status.DELETED &&
                        user.getEmail().startsWith("deleted+") &&
                        user.getPassword() != null &&
                        user.getRoles().isEmpty()
        ));
        verify(refreshTokenService).revokeAllForUser(userId);
        verify(counterMock).increment();
    }

    @Test
    void hardDeleteUser_cannotDeleteYourself_throws() {
        //given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        //when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> adminService.hardDeleteUser(id, id));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CANNOT_DELETE_YOURSELF);
    }

    @Test
    void hardDeleteUser_success_deletesAndRevokes() {
        //given
        UUID operatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User targetId = new User();
        targetId.setId(userId);
        targetId.setRoles(new HashSet<>(Set.of(new Role(UUID.randomUUID(), "ROLE_A"))));
        targetId.setStatus(Status.ACTIVE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetId));
        counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        adminService.hardDeleteUser(operatorId, userId);

        //then
        verify(userRepository).delete(targetId);
        verify(refreshTokenService).revokeAllForUser(userId);
        verify(counterMock).increment();
    }
}
    
    
    
    
    
    
    
    
    