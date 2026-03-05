package org.example.notificationservice.controller;

import org.example.notificationservice.dto.notification.NotificationDto;
import org.example.notificationservice.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationController.class)
class NotificationControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private NotificationService notificationService;

    @Test
    void findAllByUser_returnDto() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        Page<NotificationDto> page =
                new PageImpl<>(List.of(mock(NotificationDto.class)));
        when(notificationService.findAllByUserId(eq(userId), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/notifications")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());

        verify(notificationService).findAllByUserId(eq(userId), any());
    }

    @Test
    void findById_exists_returnDto() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        NotificationDto dto = mock(NotificationDto.class);

        when(notificationService.findById(userId, notificationId)).thenReturn(dto);

        mockMvc.perform(get("/api/v1/notifications/{id}", notificationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());

        verify(notificationService).findById(userId, notificationId);
    }

    @Test
    void readNotification_read() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/notifications/{id}/read", notificationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk());

        verify(notificationService).readNotification(userId, notificationId);
    }
}