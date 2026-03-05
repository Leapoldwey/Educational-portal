package org.example.videointegrationservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.videointegrationservice.dto.CreateVideoMeetingRequest;
import org.example.videointegrationservice.dto.VideoMeetingResponse;
import org.example.videointegrationservice.security.SecurityConfig;
import org.example.videointegrationservice.service.VideoMeetingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = VideoIntegrationController.class)
class VideoIntegrationControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private VideoMeetingServiceImpl service;

    private UUID bookingId;

    @BeforeEach
    public void setup() {
        bookingId = UUID.randomUUID();
    }

    @Test
    void createMeeting_created_and_payloadPassedToService() throws Exception {
        //given
        CreateVideoMeetingRequest request = new CreateVideoMeetingRequest(
                bookingId,
                "topic",
                LocalDateTime.now(),
                40
        );
        VideoMeetingResponse response = new VideoMeetingResponse(
                "https://zoom.com"
        );
        when(service.createMeeting(any(CreateVideoMeetingRequest.class))).thenReturn(response);

        //when / then
        mockMvc.perform(post("/api/v1/internal/videos/meetings")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        ArgumentCaptor<CreateVideoMeetingRequest> captor = ArgumentCaptor.forClass(CreateVideoMeetingRequest.class);
        verify(service).createMeeting(captor.capture());
        assertThat(captor.getValue()).isNotNull();
    }

    @Test
    void deleteMeeting_noContent_and_serviceCalled() throws Exception {
        //when / then
        mockMvc.perform(delete("/api/v1/internal/videos/meetings/{bookingId}", bookingId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", UUID.randomUUID()))))
                .andExpect(status().isNoContent());
        verify(service).deleteMeeting(bookingId);
    }
}