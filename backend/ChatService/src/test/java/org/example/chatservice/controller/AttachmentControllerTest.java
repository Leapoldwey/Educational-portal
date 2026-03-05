package org.example.chatservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.chatservice.dto.attachment.AttachmentCompleteRequest;
import org.example.chatservice.dto.attachment.AttachmentCompleteResponse;
import org.example.chatservice.dto.attachment.AttachmentInitRequest;
import org.example.chatservice.dto.attachment.AttachmentInitResponse;
import org.example.chatservice.exception.BusinessException;
import org.example.chatservice.exception.ErrorCode;
import org.example.chatservice.service.AttachmentService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AttachmentController.class)
class AttachmentControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AttachmentService attachmentService;

    @Test
    void init_validRequest_returnsCreatedAndCallsService() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        AttachmentInitRequest attachmentInitRequest = new AttachmentInitRequest(
                "", "", 1L
        );
        AttachmentInitResponse response = new AttachmentInitResponse(
                UUID.randomUUID(), "", "", ""
        );
        when(attachmentService.initFile(userId, conversationId, attachmentInitRequest)).thenReturn(response);

        //when / then
        mvc.perform(post("/api/v1/chats/{conversationId}/attachments/init", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attachmentInitRequest)))
                .andExpect(status().isCreated());
        ArgumentCaptor<UUID> userCaptor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<UUID> convCaptor = ArgumentCaptor.forClass(UUID.class);
        verify(attachmentService, times(1))
                .initFile(userCaptor.capture(), convCaptor.capture(), any());
        assertThat(userCaptor.getValue()).isEqualTo(userId);
        assertThat(convCaptor.getValue()).isEqualTo(conversationId);
    }

    @Test
    void init_bindingErrors_throwsBindException() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        AttachmentInitRequest request = new AttachmentInitRequest(
                "",
                "invalidDatainvalidDatainvalidDatainvalidDatainvalid" +
                        "DatainvalidDatainvalidDatainvalidDatainvalidDatainvalidDatainvalidData",
                1L
        );

        // when / then
        mvc.perform(post("/api/v1/chats/{conversationId}/attachments/init", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(attachmentService);
    }

    @Test
    void complete_validRequest_returnsCreatedAndCallsService() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        AttachmentCompleteRequest attachmentCompleteRequest = new AttachmentCompleteRequest(
                UUID.randomUUID() , 1L
        );
        AttachmentCompleteResponse response = new AttachmentCompleteResponse(
                UUID.randomUUID(), "1L"
        );
        when(attachmentService.completeInitFile(userId, attachmentCompleteRequest)).thenReturn(response);

        // when
        mvc.perform(post("/api/v1/chats/{conversationId}/attachments/complete", UUID.randomUUID())
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attachmentCompleteRequest)))
                .andExpect(status().isCreated());

        // then
        verify(attachmentService, times(1))
                .completeInitFile(eq(userId), eq(attachmentCompleteRequest));
    }

    @Test
    void complete_attachmentNotFound_throwsException() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        AttachmentCompleteRequest req = new AttachmentCompleteRequest(
                UUID.randomUUID(), 1L
        );
        when(attachmentService.completeInitFile(any(), any()))
                .thenThrow(new BusinessException(ErrorCode.ATTACHMENT_NOT_FOUND));

        // when / then
        mvc.perform(post("/api/v1/chats/{conversationId}/attachments/complete", conversationId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
        verify(attachmentService).completeInitFile(any(), any());
    }
}