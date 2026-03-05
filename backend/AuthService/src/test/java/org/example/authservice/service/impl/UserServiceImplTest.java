package org.example.authservice.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.authservice.dto.token.TokenCreationResult;
import org.example.authservice.dto.user.*;
import org.example.authservice.entity.Role;
import org.example.authservice.entity.User;
import org.example.authservice.enums.Status;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.mapper.UserMapper;
import org.example.authservice.metrics.DynamicCounters;
import org.example.authservice.repository.OutboxRepository;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private UserMapper userMapper;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private DynamicCounters counters;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private OutboxRepository outboxRepository;
    @Mock
    private UserTokenService userTokenService;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private OutboxPublisher outboxPublisher;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void create_dataIsValid_created() {
        // given
        CreatingUser dto = new CreatingUser("user@mail.ru", "plainPass123");
        when(userRepository.existsUserByEmail(dto.email())).thenReturn(false);
        Role role = new Role();
        role.setId(UUID.randomUUID());
        role.setName("ROLE_STUDENT");
        when(roleRepository.findByName("ROLE_STUDENT")).thenReturn(Optional.of(role));
        TokenCreationResult token = mock(TokenCreationResult.class);
        when(userTokenService.createToken(any(), eq("VERIFICATION"), isNull(), any(Duration.class)))
                .thenReturn(token);
        CreatedUser mapped = new CreatedUser(
                UUID.randomUUID(),
                "user@mail.ru",
                Status.UNVERIFIED.name(),
                Set.of(role.getName()),
                LocalDateTime.now()
        );
        when(userMapper.toCreatedDto(any())).thenReturn(mapped);
        when(passwordEncoder.encode(dto.password())).thenReturn("encoded-password");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        CreatedUser result = userService.create(dto);

        // then
        verify(userRepository).existsUserByEmail(dto.email());
        verify(roleRepository).findByName("ROLE_STUDENT");
        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("user@mail.ru");
        assertThat(saved.getPassword()).isEqualTo("encoded-password");
        assertThat(saved.getStatus()).isEqualTo(Status.UNVERIFIED);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getRoles()).containsExactly(role);

        verify(userTokenService).createToken(saved.getId(), "VERIFICATION", null, Duration.ofHours(24));
        verify(outboxPublisher).publishTokenEvent(
                eq(token),
                eq(saved.getId()),
                eq("user@mail.ru"),
                eq("CREATE_USER"),
                eq("VERIFICATION"),
                eq("auth.created")
        );
        assertThat(result).isSameAs(mapped);
    }
    
    @Test
    void create_emailAlreadyExists_throwBusinessException() {
        // given
        CreatingUser dto = new CreatingUser("exists@mail.ru", "pwd");
        when(userRepository.existsUserByEmail(dto.email())).thenReturn(true);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.create(dto));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.EMAIL_ALREADY_EXIST);
        assertThat(ex.getArgs()).contains(dto.email());
        verify(userRepository, never()).save(any());
        verify(userTokenService, never()).createToken(any(), any(), any(), any());
    }

    @Test
    void create_roleNotFound_throwBusinessException() {
        // given
        CreatingUser dto = new CreatingUser("new@mail.ru", "pwd");
        when(userRepository.existsUserByEmail(dto.email())).thenReturn(false);
        when(roleRepository.findByName("ROLE_STUDENT"))
                .thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.create(dto));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_NOT_FOUND);
        verify(userRepository, never()).save(any());
    }

    @Test
    void findEmailById_existing_returnsUserEmailDto() {
        // given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setEmail("e@mail.ru");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        // when
        UserEmailDto dto = userService.findEmailById(id);

        // then
        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(id);
        assertThat(dto.email()).isEqualTo("e@mail.ru");
    }

    @Test
    void findById_existing_returnDto() {
        // given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        UserDto dto = new UserDto(
                id,
                "a@b",
                "plainPass123",
                "SomeStatus",
                Set.of("Student"),
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(userMapper.toDto(user)).thenReturn(dto);

        // when
        UserDto result = userService.findById(id);

        // then
        assertThat(result).isSameAs(dto);
        verify(userRepository).findById(id);
    }

    @Test
    void findById_notFound_throwBusinessException() {
        // given
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.findById(id));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void findAll_withIds_returnsPageOfDtos() {
        // given
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        Page<UUID> idsPage = new PageImpl<>(List.of(id1, id2), pageable, 2);
        when(userRepository.findIds(pageable)).thenReturn(idsPage);
        User u1 = new User(); u1.setId(id1);
        User u2 = new User(); u2.setId(id2);
        when(userRepository.findAllByIdInWithRoles(idsPage.getContent())).thenReturn(List.of(u2, u1));
        UserDto d1 = new UserDto(
                id1, "a@b", null,
                "ACTIVE", Set.of("Student"), LocalDateTime.now(), LocalDateTime.now()
        );
        UserDto d2 = new UserDto(
                id2, "b@b", null,
                "ACTIVE", Set.of("Student"), LocalDateTime.now(), LocalDateTime.now()
        );
        when(userMapper.toDto(u1)).thenReturn(d1);
        when(userMapper.toDto(u2)).thenReturn(d2);

        // when
        Page<UserDto> page = userService.findAll(pageable);

        // then
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).containsExactly(d1, d2);
        verify(userRepository).findIds(pageable);
        verify(userRepository).findAllByIdInWithRoles(idsPage.getContent());
    }

    @Test
    void findAll_whenNoIds_returnsEmptyPage() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        Page<UUID> emptyIds = new PageImpl<>(Collections.emptyList(), pageable, 0);
        when(userRepository.findIds(pageable)).thenReturn(emptyIds);

        // when
        Page<UserDto> page = userService.findAll(pageable);

        // then
        assertThat(page.getTotalElements()).isEqualTo(0);
        assertThat(page.getContent()).isEmpty();
        verify(userRepository).findIds(pageable);
        verify(userRepository, never()).findAllByIdInWithRoles(any());
    }

    @Test
    void confirmEmailVerification_existing_setsActive_andPublishesOutbox() {
        // given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setEmail("x@y");
        user.setStatus(Status.UNVERIFIED);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        userService.confirmEmailVerification(id);

        // then
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(Status.ACTIVE);

        verify(outboxPublisher).confirmEmailVerifEvent(eq(id), eq("x@y"), any(LocalDateTime.class));
    }

    @Test
    void confirmEmailVerification_notFound_throw() {
        // given
        UUID id = UUID.randomUUID();

        when(userRepository.findById(id)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, ()
                -> userService.confirmEmailVerification(id));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void changePassword_valid_changesAndPublishesOutbox() {
        // given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setEmail("u@e");
        user.setPassword("encoded-old");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        ChangePassword cp = new ChangePassword("oldRaw", "plainPass123");
        when(passwordEncoder.matches(cp.oldPassword(), user.getPassword())).thenReturn(true);
        when(passwordEncoder.matches(cp.oldPassword(), cp.newPassword())).thenReturn(false);
        when(passwordEncoder.encode(cp.newPassword())).thenReturn("encoded-new");
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        userService.changePassword(id, cp);

        // then
        verify(userRepository).save(argThat(u -> "encoded-new".equals(u.getPassword())));
        verify(outboxPublisher).changePassEvent(eq(id), eq("u@e"), any(LocalDateTime.class));
    }

    @Test
    void changePassword_userNotFound_throw() {
        // given
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        ChangePassword cp = new ChangePassword("old", "new");

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.changePassword(userId, cp));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void changePassword_oldPasswordMismatch_throw() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setPassword("encoded-old");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        ChangePassword cp = new ChangePassword("wrongOld", "new");
        when(passwordEncoder.matches(cp.oldPassword(), user.getPassword())).thenReturn(false);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.changePassword(userId, cp));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ERROR_CHANGE_PASSWORD);
    }

    @Test
    void changePassword_newPasswordSameAsOld_throw() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setPassword("encoded-old");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        ChangePassword cp = new ChangePassword("oldRaw", "newRaw");
        when(passwordEncoder.matches(cp.oldPassword(), user.getPassword())).thenReturn(true);
        when(passwordEncoder.matches(cp.oldPassword(), cp.newPassword())).thenReturn(true);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.changePassword(userId, cp));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ERROR_CHANGE_PASSWORD);
    }

    @Test
    void forgotPassword_userFound_tokenPublished_viaOutboxPublisher() {
        // given
        ForgotEmail fe = new ForgotEmail("some@mail.ru");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(fe.email());
        when(userRepository.findUserByEmail(fe.email().trim().toLowerCase())).thenReturn(Optional.of(user));

        TokenCreationResult token = mock(TokenCreationResult.class);
        when(userTokenService.createToken(user.getId(), "PASSWORD_RESET", null, Duration.ofHours(24))).thenReturn(token);

        // when
        userService.forgotPassword(fe);

        // then
        verify(userTokenService).createToken(user.getId(), "PASSWORD_RESET", null, Duration.ofHours(24));
        verify(outboxPublisher).publishTokenEvent(
                eq(token),
                eq(user.getId()),
                eq(fe.email()),
                eq("FORGOT_PASSWORD"),
                eq("PASSWORD_RESET"),
                eq("auth.forgot-pass")
        );
    }

    @Test
    void confirmPasswordReset_invalidPassword_nullOrBlank_throw() {
        // given
        UUID id = UUID.randomUUID();

        BusinessException ex1 = assertThrows(BusinessException.class, () -> userService.confirmPasswordReset(id, null));
        assertThat(ex1.getErrorCode()).isEqualTo(ErrorCode.PASSWORD_IS_NOT_VALID);

        BusinessException ex2 = assertThrows(BusinessException.class, () -> userService.confirmPasswordReset(id, "   "));
        assertThat(ex2.getErrorCode()).isEqualTo(ErrorCode.PASSWORD_IS_NOT_VALID);
    }

    @Test
    void confirmPasswordReset_invalidPassword_length_throw() {
        // given
        UUID id = UUID.randomUUID();
        String shortPwd = "short";
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.confirmPasswordReset(id, shortPwd));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PASSWORD_IS_NOT_VALID);
    }

    @Test
    void confirmPasswordReset_userNotFound_throw() {
        // given
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, ()
                -> userService.confirmPasswordReset(id, "validPassword12"));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void confirmPasswordReset_newPasswordSameAsOld_throw() {
        // given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setPassword("encoded-old");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        String newPwd = "newPassword123";
        when(passwordEncoder.matches(newPwd, user.getPassword())).thenReturn(true);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.confirmPasswordReset(id, newPwd));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ERROR_CHANGE_PASSWORD);
    }

    @Test
    void confirmPasswordReset_success_revokesAndPublishesOutbox() {
        // given
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setId(id);
        user.setEmail("u@e");
        user.setPassword("encoded-old");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        String newPwd = "newValidPassword12";
        when(passwordEncoder.matches(newPwd, user.getPassword())).thenReturn(false);
        when(passwordEncoder.encode(newPwd)).thenReturn("encoded-new");
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        userService.confirmPasswordReset(id, newPwd);

        // then
        verify(userRepository).save(argThat(u -> "encoded-new".equals(u.getPassword())));
        verify(refreshTokenService).revokeAllForUser(id);
        verify(outboxPublisher).confirmPassResetEvent(eq(id), eq("u@e"), any(LocalDateTime.class));
    }

    @Test
    void changeEmail_newEmailExists_throw() {
        // given
        UUID id = UUID.randomUUID();
        ChangeEmail change = new ChangeEmail("exists@mail.ru");
        when(userRepository.existsUserByEmail(change.newEmail())).thenReturn(true);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.changeEmail(id, change));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.EMAIL_ALREADY_EXIST);
    }

    @Test
    void changeEmail_valid_tokenPublished_outboxPublisher() {
        // given
        UUID id = UUID.randomUUID();
        ChangeEmail change = new ChangeEmail("new@mail.ru");
        when(userRepository.existsUserByEmail(change.newEmail())).thenReturn(false);
        Map<String, String> meta = Map.of("new_email", change.newEmail());
        TokenCreationResult token = mock(TokenCreationResult.class);
        when(userTokenService.createToken(eq(id), eq("EMAIL_CHANGE"), eq(meta), any(Duration.class)))
                .thenReturn(token);

        // when
        userService.changeEmail(id, change);

        // then
        verify(userTokenService).createToken(eq(id), eq("EMAIL_CHANGE"), eq(meta), eq(Duration.ofHours(24)));
        verify(outboxPublisher).publishTokenEvent(
                eq(token),
                eq(id),
                eq(meta.get("new_email")),
                eq("EMAIL_CHANGE"),
                eq("EMAIL_CHANGE"),
                eq("auth.changed-email")
        );
    }

    @Test
    void confirmEmailChange_newEmailNullOrBlank_throw() {
        // given
        UUID id = UUID.randomUUID();
        BusinessException ex1 = assertThrows(BusinessException.class, () -> userService.confirmEmailChange(id, null));
        assertThat(ex1.getErrorCode()).isEqualTo(ErrorCode.EMAIL_MISSING);

        BusinessException ex2 = assertThrows(BusinessException.class, ()
                -> userService.confirmEmailChange(id, "   "));
        assertThat(ex2.getErrorCode()).isEqualTo(ErrorCode.EMAIL_MISSING);
    }

    @Test
    void confirmEmailChange_newEmailExists_throw() {
        // given
        UUID id = UUID.randomUUID();
        String newEmail = "already@mail.ru";
        when(userRepository.existsUserByEmail(newEmail)).thenReturn(true);

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.confirmEmailChange(id, newEmail));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.EMAIL_ALREADY_EXIST);
    }

    @Test
    void confirmEmailChange_userNotFound_throw() {
        // given
        UUID id = UUID.randomUUID();
        String newEmail = "a@b.com";
        when(userRepository.existsUserByEmail(newEmail)).thenReturn(false);
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        // when / then
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.confirmEmailChange(id, newEmail));
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
    }

    @Test
    void confirmEmailChange_success_emailUpdated_andPublishesOutbox() {
        // given
        UUID id = UUID.randomUUID();
        String newEmail = "updated@mail.ru";
        when(userRepository.existsUserByEmail(newEmail)).thenReturn(false);
        User user = new User();
        user.setId(id);
        user.setEmail("old@mail.ru");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        // when
        userService.confirmEmailChange(id, newEmail);

        // then
        verify(userRepository).save(argThat(u -> newEmail.equals(u.getEmail())));
        verify(outboxPublisher).confirmEmailChangeEvent(eq(id), eq(newEmail), any(LocalDateTime.class));
    }
}