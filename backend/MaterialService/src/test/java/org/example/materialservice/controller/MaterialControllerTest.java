package org.example.materialservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.materialservice.dto.attachment.AttachmentCompleteResponse;
import org.example.materialservice.dto.attachment.AttachmentInitRequest;
import org.example.materialservice.dto.attachment.AttachmentInitResponse;
import org.example.materialservice.dto.material.*;
import org.example.materialservice.dto.recipient.CreatedMaterialRecipient;
import org.example.materialservice.dto.recipient.CreatingMaterialRecipient;
import org.example.materialservice.dto.recipient.MaterialRecipientDto;
import org.example.materialservice.enums.ActorType;
import org.example.materialservice.service.AttachmentService;
import org.example.materialservice.service.MaterialRecipientService;
import org.example.materialservice.service.MaterialService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = MaterialController.class)
class MaterialControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired

    private ObjectMapper objectMapper;
    @MockitoBean
    private MaterialService materialService;
    @MockitoBean
    private AttachmentService attachmentService;
    @MockitoBean
    private MaterialRecipientService materialRecipientService;

    @Autowired
    private MaterialController materialController;

    @Test
    void init_dataIsValid_created() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        AttachmentInitResponse responseMock = mock(AttachmentInitResponse.class);
        when(attachmentService.initFile(eq(userId), any())).thenReturn(responseMock);
        String body = "{}";

        //when / then
        mockMvc.perform(post("/api/v1/materials/attachments/init")
                        .with(jwt().jwt(jwt ->
                                jwt.subject(userId.toString()).claim("roles", List.of("ROLE_USER"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        verify(attachmentService, times(1)).initFile(eq(userId), any());
    }

    @Test
    void init_bindingErrors_throwBindException() throws Exception {
        //given
        AttachmentInitRequest req = new AttachmentInitRequest(
                "name",
                "invalidContentTypeinvalidContentTypeinvalidContentTypeinvalidContentTypeinvalidContentType" +
                        "invalidContentTypeinvalidContentTypeinvalidContentTypeinvalidContentTypeinvalidContentType",
                1L
        );

        // when/ then
        mockMvc.perform(post("/api/v1/materials/attachments/init")
                        .with(jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString())))
                        .content(objectMapper.writeValueAsString(req))
                        .contentType(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest());
        verifyNoInteractions(attachmentService);
    }

    @Test
    void complete_dataIsValid_created() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        AttachmentCompleteResponse responseMock = mock(AttachmentCompleteResponse.class);
        when(attachmentService.completeInitFile(eq(userId), any())).thenReturn(responseMock);
        String body = "{}";

        //when / then
        mockMvc.perform(post("/api/v1/materials/attachments/complete")
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        verify(attachmentService, times(1)).completeInitFile(eq(userId), any());
    }

    @Test
    void openMaterial_redirectsToUrl_andPassesAdminFlag() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        String url = "https://example.com/file";
        when(attachmentService.openMaterialById(eq(materialId), eq(userId), eq(ActorType.TUTOR), eq(true)))
                .thenReturn(url);

        //when /then
        mockMvc.perform(get("/api/v1/materials/{materialId}/open", materialId)
                        .with(jwt().jwt(jwt ->
                                jwt.subject(userId.toString()).claim("roles", List.of("ROLE_ADMIN"))))
                        .header("X-Actor-Type", ActorType.TUTOR.name()))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", url));
        verify(attachmentService, times(1)).openMaterialById(eq(materialId), eq(userId), eq(ActorType.TUTOR), eq(true));
    }

    @Test
    void getUrl_returnsMapWithUrl_andPassesNonAdminFlag() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        String url = "url";
        when(attachmentService.openMaterialById(eq(materialId), eq(userId), eq(ActorType.STUDENT), eq(false)))
                .thenReturn(url);

        //when /then
        mockMvc.perform(get("/api/v1/materials/{materialId}/url", materialId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of())))
                        .header("X-Actor-Type", ActorType.STUDENT.name()))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(Map.of("url", url))));
        verify(attachmentService, times(1))
                .openMaterialById(eq(materialId), eq(userId), eq(ActorType.STUDENT), eq(false));
    }

    @Test
    void downloadMaterial_returnsBodyAndHeaders() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        StreamingResponseBody body = outputStream -> {
            outputStream.write("ok".getBytes());
        };
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"file.txt\"");
        DownloadMaterialResult result = mock(DownloadMaterialResult.class);
        when(result.body()).thenReturn(body);
        when(result.headers()).thenReturn(headers);
        when(attachmentService.downloadMaterial(eq(materialId), eq(userId), eq(ActorType.TUTOR), eq(false))).thenReturn(result);

        //when / then
        MockHttpServletResponse response = mockMvc
                .perform(get("/api/v1/materials/{materialId}/download", materialId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of())))
                        .header("X-Actor-Type", ActorType.TUTOR.name()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();
        assertThat(response.getHeader(HttpHeaders.CONTENT_DISPOSITION))
                .isEqualTo("attachment; filename=\"file.txt\"");
        verify(attachmentService, times(1))
                .downloadMaterial(eq(materialId), eq(userId), eq(ActorType.TUTOR), eq(false));
    }

    @Test
    void create_dataIsValid_created() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        CreatedMaterial createdMaterial = mock(CreatedMaterial.class);
        when(materialService.create(eq(userId), any())).thenReturn(createdMaterial);
        String body = "{}";

        //when /then
        mockMvc.perform(post("/api/v1/materials")
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        verify(materialService, times(1)).create(eq(userId), any());
    }

    @Test
    void create_bindingErrors_throwBindException() throws Exception {
        //given
        String title = "invalidTitle";
        for (int i = 0; i < 10; i++) {
            title += title;
        }
        CreatingMaterial creatingMaterial = new CreatingMaterial(
                title,
                "decr",
                UUID.randomUUID(),
                "xml",
                "true",
                Map.of(),
                false
        );

        //when / then
        mockMvc.perform(post("/api/v1/materials")
                        .with(jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString())))
                        .content(objectMapper.writeValueAsString(objectMapper.writeValueAsString(creatingMaterial)))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(materialService);
    }

    @Test
    void update_dataIsValid_ok() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UpdatedMaterial updatedMaterial = mock(UpdatedMaterial.class);
        when(materialService.updateById(eq(materialId), eq(userId), any())).thenReturn(updatedMaterial);
        String body = "{}";

        //when / then
        mockMvc.perform(put("/api/v1/materials/{materialId}", materialId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
        verify(materialService, times(1)).updateById(eq(materialId), eq(userId), any());
    }

    @Test
    void update_bindingErrors_throwBindException() throws Exception {
        //given
        String title = "invalidTitle";
        for (int i = 0; i < 10; i++) {
            title+=title;
        }
        UpdatingMaterial updatingMaterial = new UpdatingMaterial(
                title,
                "decr",
                UUID.randomUUID(),
                "type",
                "visbl",
                Map.of(),
                false
        );

        //when / then
        mockMvc.perform(post("/api/v1/materials")
                        .with(jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString())))
                        .content(objectMapper.writeValueAsString(objectMapper.writeValueAsString(updatingMaterial)))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(materialService);
    }

    @Test
    void findById_returnsMaterialDto_andPassesAdminFlag() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        MaterialDto dto = mock(MaterialDto.class);
        when(materialService.findById(eq(materialId), eq(userId), eq(ActorType.TUTOR), eq(true))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/materials/{materialId}", materialId)
                        .with(jwt().jwt(jwt ->
                                jwt.subject(userId.toString()).claim("roles", List.of("ROLE_SUPERADMIN"))))
                        .header("X-Actor-Type", ActorType.TUTOR.name()))
                .andExpect(status().isOk());

        verify(materialService, times(1))
                .findById(eq(materialId), eq(userId), eq(ActorType.TUTOR), eq(true));
    }

    @Test
    void findAll_returnsPage() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        MaterialDto dto = mock(MaterialDto.class);
        Page<MaterialDto> page = new PageImpl<>(List.of(dto));
        when(materialService.findAll(eq(userId), eq(ActorType.TUTOR), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/materials")
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of())))
                        .header("X-Actor-Type", ActorType.TUTOR.name()))
                .andExpect(status().isOk());

        verify(materialService, times(1))
                .findAll(eq(userId), eq(ActorType.TUTOR), any(Pageable.class));
    }

    @Test
    void findAllByTutor_returnsPage() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        MaterialDto dto = mock(MaterialDto.class);
        Page<MaterialDto> page = new PageImpl<>(List.of(dto));
        when(materialService.findAllByTutorId(eq(userId), eq(tutorId), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/materials/by-tutor/{tutorId}", tutorId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of()))))
                .andExpect(status().isOk());
        verify(materialService, times(1))
                .findAllByTutorId(eq(userId), eq(tutorId), any(Pageable.class));
    }

    @Test
    void deleteById_noContent_andPassesAdminFlag() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();

        //when / then
        mockMvc.perform(delete("/api/v1/materials/{materialId}", materialId)
                        .with(jwt().jwt(jwt ->
                                jwt.subject(userId.toString()).claim("roles", List.of("ROLE_ADMIN")))))
                .andExpect(status().isNoContent());
        verify(materialService, times(1)).deleteById(eq(materialId), eq(userId), eq(true));
    }

    @Test
    void addMaterialRecipient_valid_created() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        CreatedMaterialRecipient recipient = mock(CreatedMaterialRecipient.class);
        when(materialRecipientService.addRecipient(eq(userId), any())).thenReturn(List.of(recipient));
        String body = "{}";

        //when / then
        mockMvc.perform(post("/api/v1/materials/assign-recipient")
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of())) )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        verify(materialRecipientService, times(1)).addRecipient(eq(userId), any());
    }

    @Test
    void addMaterialRecipient_bindingErrors_throwBindException() throws Exception {
        //given
        List<UUID> userIds = new ArrayList<>(51);
        for (int i = 0; i < 52; i++) {
            userIds.add(UUID.randomUUID());
        }
        CreatingMaterialRecipient dto = new CreatingMaterialRecipient(
                UUID.randomUUID(),
                userIds
        );

        //when / then
        mockMvc.perform(put("/api/v1/materials/assign-recipient")
                        .with(jwt().jwt(jwt -> jwt.subject(userIds.toString())))
                        .content(objectMapper.writeValueAsString(objectMapper.writeValueAsString(dto)))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(materialService);
    }

    @Test
    void deleteMaterialRecipientById_noContent() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();

        //when / then
        mockMvc.perform(delete("/api/v1/materials/{materialId}/{recipientId}", materialId, recipientId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of()))))
                .andExpect(status().isNoContent());

        verify(materialRecipientService, times(1))
                .removeRecipientById(eq(userId), eq(recipientId), eq(materialId));
    }

    @Test
    void findRecipientById_returnsDto() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        MaterialRecipientDto dto = mock(MaterialRecipientDto.class);
        when(materialRecipientService.findById(eq(userId), eq(recipientId))).thenReturn(dto);

        //when / then
        mockMvc.perform(get("/api/v1/materials/recipients/{recipientId}", recipientId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of()))))
                .andExpect(status().isOk());
        verify(materialRecipientService, times(1)).findById(eq(userId), eq(recipientId));
    }

    @Test
    void findAllByMaterialId_returnsPage() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        MaterialRecipientDto dto = mock(MaterialRecipientDto.class);
        Page<MaterialRecipientDto> page = new PageImpl<>(List.of(dto));
        when(materialRecipientService.findByMaterialId(eq(userId), eq(materialId), any(Pageable.class))).thenReturn(page);

        //when / then
        mockMvc.perform(get("/api/v1/materials/{materialId}/recipients", materialId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of()))))
                .andExpect(status().isOk());
        verify(materialRecipientService, times(1)).findByMaterialId(eq(userId), eq(materialId), any(Pageable.class));
    }

    @Test
    void markSeenById_noContent() throws Exception {
        //given
        UUID userId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();

        //when / then
        mockMvc.perform(post("/api/v1/materials/{materialId}/mark-seen", materialId)
                        .with(jwt().jwt(jwt -> jwt.subject(userId.toString()).claim("roles", List.of()))))
                .andExpect(status().isNoContent());

        verify(materialRecipientService, times(1)).markSeen(eq(userId), eq(materialId));
    }
}