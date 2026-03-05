package org.example.authservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.authservice.dto.user.*;
import org.example.authservice.security.SecurityConfig;
import org.example.authservice.service.RateLimiterService;
import org.example.authservice.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = UserController.class)
class UserControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;
    @MockitoBean
    private UserDetailsService userDetailsService;
    @MockitoBean
    private RateLimiterService rateLimiterService;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void create_dataIsValid_returnsCreated() throws Exception {
        //given
        CreatingUser creatingUser = new CreatingUser("a@mail.ru", "passwordpasswordpassword");
        CreatedUser created = new CreatedUser(
                UUID.randomUUID(),
                creatingUser.email(),
                "UNVERIFIED",
                Set.of(),
                LocalDateTime.now());
        when(userService.create(any())).thenReturn(created);

        // when /then
        mvc.perform(post("/api/v1/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creatingUser)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(creatingUser.email()));
        verify(userService).create(any(CreatingUser.class));
    }

    @Test
    void findAll_returnsPage() throws Exception {
        //given
        Pageable pageable = PageRequest.of(0, 20);
        UserDto userDto = new UserDto(
                UUID.randomUUID(),
                "a@mail.ru",
                null,
                "ACTIVE",
                Set.of("S"),
                null,
                null);
        Page<UserDto> page = new PageImpl<>(List.of(userDto), pageable, 1);
        when(userService.findAll(any(Pageable.class))).thenReturn(page);

        //when / then
        mvc.perform(get("/api/v1/users").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("a@mail.ru"));
        verify(userService).findAll(any(Pageable.class));
    }

    @Test
    void list_anonymous_forbidden() throws Exception {
        // when / then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void findById_returnsUserDto() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        UserDto dto = new UserDto(id, "a@mail.ru", null, "ACTIVE", Set.of(), null, null);
        when(userService.findById(id)).thenReturn(dto);

        // when / then
        mvc.perform(get("/api/v1/users/" + id)
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                                .jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("a@mail.ru"));

        verify(userService).findById(id);
    }

    @Test
    void findEmailById_requiresScopeInternal_andReturnsEmailDto() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        UserEmailDto emailDto = new UserEmailDto(id, "a@mail.ru");
        when(userService.findEmailById(id)).thenReturn(emailDto);

        // when / then
        mvc.perform(get("/api/v1/users/email/" + id)
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("SCOPE_internal"))
                                .jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("a@mail.ru"));
        verify(userService).findEmailById(id);
    }

    @Test
    void changePassword_callsService() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        ChangePassword changePassword = new ChangePassword("oldpasswordoldpassword","newpasswordnewpassword");

        // when / then
        mvc.perform(post("/api/v1/users/" + id + "/change-password")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                                .jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changePassword)))
                .andExpect(status().isOk());
        verify(userService).changePassword(eq(id), any(ChangePassword.class));
    }

    @Test
    void forgotPassword_postAccepted_callsService() throws Exception {
        // given
        ForgotEmail forgotEmail = new ForgotEmail("a@mail.ru");
        when(rateLimiterService.consumeIpForgotQuota(any())).thenReturn(true);
        when(rateLimiterService.consumeForgotEmailQuota(any())).thenReturn(true);
        doNothing().when(userService).forgotPassword(any());

        // when / then
        mvc.perform(post("/api/v1/users/forgot-password")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_GUEST"))
                                .jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forgotEmail)))
                .andExpect(status().isAccepted());
        verify(userService).forgotPassword(any(ForgotEmail.class));
    }

    @Test
    void changeEmail_dataIsValid_Success() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        ChangeEmail changeEmail = new ChangeEmail("new@mail.ru");

        // when / then
        mvc.perform(post("/api/v1/users/" + id + "/change-email")
                        .with(jwt()
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                                .jwt(jwt -> jwt.claim("sub", UUID.randomUUID().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changeEmail)))
                .andExpect(status().isOk());
        verify(userService).changeEmail(eq(id), any(ChangeEmail.class));
    }
}