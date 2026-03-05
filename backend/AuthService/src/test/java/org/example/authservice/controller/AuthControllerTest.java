package org.example.authservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.example.authservice.dto.ConfirmRequest;
import org.example.authservice.dto.Signin;
import org.example.authservice.dto.token.TokenPair;
import org.example.authservice.dto.user.CreatedUser;
import org.example.authservice.dto.user.CreatingUser;
import org.example.authservice.dto.user.UserDto;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.security.SecurityConfig;
import org.example.authservice.service.AuthService;
import org.example.authservice.service.RateLimiterService;
import org.example.authservice.service.UserService;
import org.example.authservice.service.UserTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = AuthController.class)
@ActiveProfiles("test")
class AuthControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;
    @MockitoBean
    private UserDetailsService userDetailsService;
    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private UserTokenService userTokenService;
    @MockitoBean
    private RateLimiterService rateLimiterService;

    private final String EXPIRES = "3600";
    @Autowired
    private MockMvc mockMvc;

    @Test
    void myProfile_returnsUserDto() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        UserDto dto = new UserDto(id, "test@mail.ru", null, "ACTIVE", null, null, null);


        // when / then
        when(userService.findById(id)).thenReturn(dto);
        mvc.perform(get("/api/v1/auth/me")
                .with(jwt().jwt(jwt -> jwt.subject(id.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@mail.ru"));
    }

    @Test
    void register_returnsCreated() throws Exception {
        // given
        CreatingUser creatingUser = new CreatingUser("test@mail.ru", "passwordpassword");
        CreatedUser createdUser =
                new CreatedUser(UUID.randomUUID(), creatingUser.email(), "UNVERIFIED", Set.of(), null);

        // when / then
        when(userService.create(any())).thenReturn(createdUser);
        when(rateLimiterService.consumeRegisterEmailQuota(anyString())).thenReturn(true);
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creatingUser)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(creatingUser.email()));
    }

    @Test
    void register_whenRateLimitExceeded_returns429() throws Exception {
        //given
        CreatingUser creatingUser = new CreatingUser("test@mail.ru", "passwordpassword");

        // when / then
        when(rateLimiterService.consumeRegisterEmailQuota(anyString()))
                .thenReturn(false);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creatingUser)))
                .andExpect(status().isTooManyRequests());
        verify(userService, never()).create(any());
    }

    @Test
    void login_success_returnsTokenAndExpires() throws Exception {
        // given
        Signin signin = new Signin("test@mail.ru", "passwordpassword");

        //when / then
        when(rateLimiterService.consumeLoginEmailQuota("test@mail.ru"))
                .thenReturn(true);
        when(authService.login(any(Signin.class), any(HttpServletResponse.class)))
                .thenReturn("access-token");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").value("access-token"))
                .andExpect(jsonPath("$.expires_in").value(EXPIRES));
        verify(authService).login(any(Signin.class), any(HttpServletResponse.class));
    }

    @Test
    void login_whenRateLimitExceeded_Throws() throws Exception {
        //given
        Signin signin = new Signin("test@mail.ru", "passwordpassword");

        // when /then
        when(rateLimiterService.consumeLoginEmailQuota("test@mail.ru"))
                .thenReturn(false);
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signin)))
                .andExpect(status().isTooManyRequests());
        verify(authService, never()).login(any(), any());
    }

    @Test
    void login_badCredentials_returnsThrows() throws Exception {
        // given
        Signin signin = new Signin("test@mail.ru", "passwordpassword");

        //when / then
        when(rateLimiterService.consumeLoginEmailQuota("test@mail.ru"))
                .thenReturn(true);
        when(authService.login(any(Signin.class), any(HttpServletResponse.class)))
                .thenThrow(new BusinessException(ErrorCode.ERROR_SIGNIN));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signin)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_success_callsService() throws Exception {
        // when / then
        mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(new Cookie("refresh_token", "refresh-token")))
                .andExpect(status().isOk());

        verify(authService).logout(eq("refresh-token"), any(HttpServletResponse.class));
    }

    @Test
    void refresh_noCookie_returnsThrows() throws Exception {
        // when / then
        mvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_success_returnsNewAccessToken() throws Exception {
        // given
        TokenPair pair = new TokenPair("new-access", "new-refresh");

        // when /then
        when(authService.refresh(eq("refresh-token"), isNull(), any(HttpServletResponse.class)))
                .thenReturn(pair);
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", "refresh-token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").value("new-access"));
    }

    @Test
    void confirm_post_and_get_delegateToUserTokenService() throws Exception {
        // given
        ConfirmRequest req = new ConfirmRequest("token-abc", "TYPE", Map.of());

        //when / then
        mvc.perform(post("/api/v1/auth/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
        verify(userTokenService).confirm(eq("token-abc"), eq("TYPE"), anyMap());

        //when / then
        mvc.perform(get("/api/v1/auth/confirm")
                        .param("token", "t")
                        .param("type", "TYPE"))
                .andExpect(status().isOk());
        verify(userTokenService).confirm(eq("t"), eq("TYPE"), eq(java.util.Collections.emptyMap()));
    }
}
