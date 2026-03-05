package org.example.notificationservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.notificationservice.dto.notificationPreference.EnabledChannelDto;
import org.example.notificationservice.dto.notificationPreference.NotificationPreferenceDto;
import org.example.notificationservice.dto.notificationPreference.UpdatedNotificationPreference;
import org.example.notificationservice.dto.notificationPreference.UpdatingNotificationPreference;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.service.NotificationPreferenceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationPreferenceController.class)
class NotificationPreferenceControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private NotificationPreferenceService notificationPreferenceService;

    @Test
    void update_dataIsValid_updated() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UpdatingNotificationPreference request =
                new UpdatingNotificationPreference(Map.of(), Map.of());
        UpdatedNotificationPreference response =
                new UpdatedNotificationPreference(userId, Map.of(), Map.of(), Instant.now());
        when(notificationPreferenceService.update(eq(userId), any()))
                .thenReturn(response);

        //when / then
        mockMvc.perform(put("/api/v1/notification-preferences/editing")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_id").value(userId.toString()));
        verify(notificationPreferenceService).update(eq(userId), any());
    }

    @Test
    void findByUser_exists_returnDto() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        NotificationPreferenceDto dto =
                new NotificationPreferenceDto(userId, Map.of(), Map.of(), Instant.now());
        when(notificationPreferenceService.findByUserId(userId)).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/notification-preferences/viewing")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_id").value(userId.toString()));
        verify(notificationPreferenceService).findByUserId(userId);
    }

    @Test
    void findEnabledChannels_returnDtos() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        when(notificationPreferenceService.findEnabledChannels(userId))
                .thenReturn(List.of(new EnabledChannelDto(NotificationChannel.EMAIL, true)));

        //when / then
        mockMvc.perform(get("/api/v1/notification-preferences/channels")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());
        verify(notificationPreferenceService).findEnabledChannels(userId);
    }
}