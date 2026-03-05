package org.example.tutorservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.tutorservice.dto.attachment.AttachmentCompleteRequest;
import org.example.tutorservice.dto.attachment.AttachmentCompleteResponse;
import org.example.tutorservice.dto.attachment.AttachmentInitRequest;
import org.example.tutorservice.dto.attachment.AttachmentInitResponse;
import org.example.tutorservice.dto.credential.*;
import org.example.tutorservice.service.AttachmentService;
import org.example.tutorservice.service.TutorCredentialService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TutorCredentialController.class)
class TutorCredentialControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;
    @MockitoBean
    private AttachmentService attachmentService;
    @MockitoBean
    private TutorCredentialService tutorCredentialService;

    private UUID userId;
    private UUID tutorId;
    private UUID attachmentId;
    private UUID credentialId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tutorId = UUID.randomUUID();
        attachmentId = UUID.randomUUID();
        credentialId = UUID.randomUUID();
    }

    @Test
    void init_valid_created() throws Exception {
        //given
        AttachmentInitRequest request = new AttachmentInitRequest(
                "file.pdf",
                "application/pdf",
                1024L
        );
        AttachmentInitResponse response = new AttachmentInitResponse(
                attachmentId,
                "http:/file.pdf",
                "non",
                "someKey"
        );
        when(attachmentService.initFile(eq(userId), any(AttachmentInitRequest.class))).thenReturn(response);

        //when / then
        mockMvc.perform(post("/api/v1/credentials/attachments/init")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
        verify(attachmentService, times(1))
                .initFile(eq(userId), any(AttachmentInitRequest.class));
    }

    @Test
    void init_bindingErrors_badRequest() throws Exception {
        //given
        AttachmentInitRequest request = new AttachmentInitRequest(
                "file.pdf",
                "application/pdfapplication/pdfapplication/pdfapplication/pdfapplication/pdfapplication/pdf" +
                        "application/pdfapplication/pdfapplication/pdfapplication/pdfapplication/pdfapplication/pdf" +
                        "application/pdfapplication/pdfapplication/pdfapplication/pdfapplication/pdfapplication/pdf",
                1024L
        );

        //when //then
        mockMvc.perform(post("/api/v1/credentials/attachments/init")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(attachmentService);
    }

    @Test
    void complete_validCreated() throws Exception {
        //given
        AttachmentCompleteRequest request = new AttachmentCompleteRequest(
                attachmentId,
                1024L
        );
        AttachmentCompleteResponse resp = new AttachmentCompleteResponse(
                attachmentId,
                "someKey"
        );
        when(attachmentService.completeInitFile(eq(userId), any(AttachmentCompleteRequest.class))).thenReturn(resp);

        //when / then
        mockMvc.perform(post("/api/v1/credentials/attachments/complete")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
        verify(attachmentService, times(1)).completeInitFile(eq(userId), any(AttachmentCompleteRequest.class));
    }

    @Test
    void openCredential_redirectFound() throws Exception {
        //given
        when(attachmentService.openCredentialById(credentialId)).thenReturn("https://file.pdf");

        // when / then
        mockMvc.perform(get("/api/v1/credentials/{credentialId}/open", credentialId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isFound());

        verify(attachmentService, times(1)).openCredentialById(credentialId);
    }

    @Test
    void downloadCredential_streaming_ok() throws Exception {
        //given
        StreamingResponseBody body = outputStream -> {
            outputStream.write("bytes".getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
        };
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"file.pdf\"");
        DownloadMaterialResult result = mock(DownloadMaterialResult.class);
        when(result.body()).thenReturn(body);
        when(result.headers()).thenReturn(headers);
        when(attachmentService.downloadMaterial(credentialId)).thenReturn(result);

        //when / then
        mockMvc.perform(get("/api/v1/credentials/{credentialId}/download", credentialId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"file.pdf\""));
        verify(attachmentService, times(1)).downloadMaterial(credentialId);
    }

    @Test
    void create_validCreated() throws Exception {
        //given
        CreatingTutorCredential creating = new CreatingTutorCredential(
                "pdf",
                attachmentId
        );
        CreatedTutorCredential created = new CreatedTutorCredential(
                credentialId,
                tutorId,
                "pdf",
                "http://file.pdf",
                LocalDateTime.now(),
                true
        );
        when(tutorCredentialService.create(eq(userId), any(CreatingTutorCredential.class))).thenReturn(created);

        //when / then
        mockMvc.perform(post("/api/v1/credentials")
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creating)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(created.id().toString())));
        verify(tutorCredentialService, times(1)).create(eq(userId), any(CreatingTutorCredential.class));
    }

    @Test
    void update_userIsAdmin_callsServiceWithAdminTrue() throws Exception {
        UpdatingTutorCredential updating = new UpdatingTutorCredential(
                "type",
                attachmentId
        );
        UpdatedTutorCredential updated = new UpdatedTutorCredential(
                credentialId,
                tutorId,
                "pdf",
                "http://file.pdf",
                LocalDateTime.now(),
                true
        );
        when(tutorCredentialService.update(eq(userId), eq(true), eq(credentialId), any(UpdatingTutorCredential.class)))
                .thenReturn(updated);

        //when / then
        mockMvc.perform(put("/api/v1/credentials/{id}", credentialId)
                        .with(jwt().jwt(jwt -> {
                            jwt.claim("sub", userId.toString());
                            jwt.claim("roles", List.of("ROLE_ADMIN"));
                        }))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(credentialId.toString())));
        verify(tutorCredentialService, times(1))
                .update(eq(userId), eq(true), eq(credentialId), any(UpdatingTutorCredential.class));
    }

    @Test
    void update_userNotAdmin_callsServiceWithAdminFalse() throws Exception {
        //given
        UpdatingTutorCredential updating = new UpdatingTutorCredential(
                "type",
                attachmentId
        );
        UpdatedTutorCredential updated = new UpdatedTutorCredential(
                credentialId,
                tutorId,
                "pdf",
                "http://file.pdf",
                LocalDateTime.now(),
                true
        );
        when(tutorCredentialService.update(eq(userId), eq(false), eq(credentialId), any(UpdatingTutorCredential.class)))
                .thenReturn(updated);

        //when / then
        mockMvc.perform(put("/api/v1/credentials/{id}", credentialId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updating)))
                .andExpect(status().isOk());
        verify(tutorCredentialService, times(1)).
                update(eq(userId), eq(false), eq(credentialId), any(UpdatingTutorCredential.class));
    }

    @Test
    void findById_returnDto() throws Exception {
        TutorCredentialDto dto = new TutorCredentialDto(
                credentialId,
                tutorId,
                "pdf",
                "http://file.pdf",
                LocalDateTime.now(),
                true
        );
        when(tutorCredentialService.findById(credentialId)).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/credentials/{id}", credentialId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(credentialId.toString())));
        verify(tutorCredentialService, times(1)).findById(credentialId);
    }

    @Test
    void findAllByTutorId_returnDto() throws Exception {
        //given
        TutorCredentialDto dto = new TutorCredentialDto(
                credentialId,
                tutorId,
                "pdf",
                "http://file.pdf",
                LocalDateTime.now(),
                true
        );
        Page<TutorCredentialDto> page = new PageImpl<>(List.of(dto));
        when(tutorCredentialService.findAllByTutorId(eq(tutorId), any())).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/credentials/tutor/{id}", tutorId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString())))
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk());
        verify(tutorCredentialService, times(1)).findAllByTutorId(eq(tutorId), any());
    }

    @Test
    void deleteById_callsServiceWithCorrectFlags() throws Exception {
        //given
        doNothing().when(tutorCredentialService).deleteById(eq(userId), eq(false), eq(credentialId));

        //when / then
        mockMvc.perform(delete("/api/v1/credentials/{id}", credentialId)
                        .with(jwt().jwt(jwt -> jwt.claim("sub", userId.toString()))))
                .andExpect(status().isNoContent());

        verify(tutorCredentialService, times(1))
                .deleteById(eq(userId), eq(false), eq(credentialId));
    }
}