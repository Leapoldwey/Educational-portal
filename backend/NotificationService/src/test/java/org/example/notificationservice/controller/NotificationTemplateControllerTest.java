package org.example.notificationservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.notificationservice.dto.notificationTemplate.*;
import org.example.notificationservice.service.NotificationTemplateService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationTemplateController.class)
class NotificationTemplateControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private NotificationTemplateService notificationTemplateService;

    @Test
    void save_dataIsValid_created() throws Exception {
        //given
        CreatingNotificationTemplate request =
                new CreatingNotificationTemplate("code", "name", "desc", "subj", "body");
        CreatedNotificationTemplate response =
                new CreatedNotificationTemplate("1", "code", "name", "desc", "subj", "body",
                        Instant.now());
        when(notificationTemplateService.save(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/notification-templates")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID())))
                        .content(objectMapper.writeValueAsString(request))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("code"));

        verify(notificationTemplateService).save(any());
    }

    @Test
    void update_dataIsValid_updated() throws Exception {
        //given
        UUID id = UUID.randomUUID();
        UpdatingNotificationTemplate request =
                new UpdatingNotificationTemplate("code", "name", "desc", "subj", "body");
        UpdatedNotificationTemplate response =
                new UpdatedNotificationTemplate("1", "code", "name", "desc", "subj", "body",
                        Instant.now(), Instant.now());
        when(notificationTemplateService.update(eq(id), any())).thenReturn(response);

        /// whem / then
        mockMvc.perform(put("/api/v1/notification-templates/{id}", id)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("name"));
        verify(notificationTemplateService).update(eq(id), any());
    }

    @Test
    void findById_exists_returnDto() throws Exception {
        //given
        UUID id = UUID.randomUUID();
        NotificationTemplateDto dto = mock(NotificationTemplateDto.class);
        when(notificationTemplateService.findById(id)).thenReturn(dto);

        //when /then
        mockMvc.perform(get("/api/v1/notification-templates/{id}", id)
                .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID()))))
                .andExpect(status().isOk());

        verify(notificationTemplateService).findById(id);
    }

    @Test
    void findAll_returnDtos() throws Exception {
        //given
        Page<NotificationTemplateDto> page =
                new PageImpl<>(List.of(mock(NotificationTemplateDto.class)));
        when(notificationTemplateService.findAll(any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/notification-templates")
                .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID()))))
                .andExpect(status().isOk());
        verify(notificationTemplateService).findAll(any());
    }

    @Test
    void delete_exists_noContent() throws Exception {
        //given
        UUID id = UUID.randomUUID();
        //when / then
        mockMvc.perform(delete("/api/v1/notification-templates/{id}", id)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID()))))
                .andExpect(status().isNoContent());
        verify(notificationTemplateService).deleteById(id);
    }
}