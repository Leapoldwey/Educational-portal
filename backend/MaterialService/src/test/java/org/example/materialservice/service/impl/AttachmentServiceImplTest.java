package org.example.materialservice.service.impl;

import org.example.materialservice.config.S3Properties;
import org.example.materialservice.dto.attachment.AttachmentCompleteRequest;
import org.example.materialservice.dto.attachment.AttachmentInitRequest;
import org.example.materialservice.dto.attachment.AttachmentInitResponse;
import org.example.materialservice.dto.attachment.PresignedUpload;
import org.example.materialservice.dto.material.DownloadMaterialResult;
import org.example.materialservice.entity.Attachment;
import org.example.materialservice.entity.Material;
import org.example.materialservice.enums.ActorType;
import org.example.materialservice.enums.Visibility;
import org.example.materialservice.exception.BusinessException;
import org.example.materialservice.repository.AttachmentRepository;
import org.example.materialservice.repository.MaterialRepository;
import org.example.materialservice.service.S3Service;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceImplTest {
    @Mock
    private S3Client s3Client;
    @Mock
    private S3Service s3Service;
    @Mock
    private S3Properties s3Properties;
    @Mock
    private MaterialRepository materialRepository;
    @Mock
    private AttachmentRepository attachmentRepository;

    @Spy
    @InjectMocks
    private AttachmentServiceImpl service;

    @Test
    void initFile_validRequest_returnsInitResponse() {
        //given
        UUID userId = UUID.randomUUID();
        AttachmentInitRequest request = new AttachmentInitRequest(
                "file.pdf", 
                "application/pdf", 
                1024L
        );
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(10_000L);
        when(s3Properties.getAllowedContentTypes()).thenReturn(List.of("application/pdf"));
        PresignedUpload upload = mock(PresignedUpload.class);
        when(upload.url()).thenReturn("https://s3/upload");
        when(upload.expiresAt()).thenReturn(Instant.now().plus(Duration.ofMinutes(15)));
        when(s3Service.presignPut(anyString(), eq("application/pdf"), any())).thenReturn(upload);

        //when
        AttachmentInitResponse resp = service.initFile(userId, request);

        //then
        assertThat(resp).isNotNull();
        assertThat(resp.attachmentId()).isNotNull();
        assertThat(resp.storageKey()).isNotBlank();
        verify(attachmentRepository).save(any());
        verify(s3Service).presignPut(anyString(), eq("application/pdf"), any());
    }

    @Test
    void initFile_fileTooLarge_throwsException() {
        // given
        UUID userId = UUID.randomUUID();
        AttachmentInitRequest request = new AttachmentInitRequest(
                "big.bin",
                "application/octet-stream",
                20_000L
        );
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(10_000L);

        //when / then
        assertThrows(BusinessException.class, () -> service.initFile(userId, request));
        verifyNoInteractions(s3Service);
        verifyNoInteractions(attachmentRepository);
    }

    @Test
    void initFile_incorrectContentType_throwsException() {
        // given
        UUID userId = UUID.randomUUID();
        AttachmentInitRequest request = new AttachmentInitRequest(
                "file.txt",
                "text/plain",
                100L
        );
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(1_000L);
        when(s3Properties.getAllowedContentTypes()).thenReturn(List.of("application/pdf"));

        //when / then
        assertThrows(BusinessException.class, () -> service.initFile(userId, request));
        verifyNoInteractions(s3Service);
        verifyNoInteractions(attachmentRepository);
    }

    @Test
    void completeInitFile_success_updatesAttachmentAndReturnsResponse() {
        // given
        UUID userId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        Attachment existing = new Attachment();
        existing.setId(attachmentId);
        existing.setUploaderId(userId);
        existing.setStorageKey("k");
        existing.setFilename("f.txt");
        existing.setContentType("text/plain");
        existing.setSize(null);
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(existing));
        HeadObjectResponse head = mock(HeadObjectResponse.class);
        when(head.contentLength()).thenReturn(2048L);
        when(head.contentType()).thenReturn("text/plain");
        when(s3Service.headObject("k")).thenReturn(head);
        when(s3Properties.getMaxFileSizeBytes()).thenReturn(10_000L);
        when(s3Properties.getAllowedContentTypes()).thenReturn(List.of("text/plain"));

        //when
        var resp = service.completeInitFile(userId, new AttachmentCompleteRequest(attachmentId, null));

        //then
        assertThat(resp).isNotNull();
        assertThat(resp.attachmentId()).isEqualTo(attachmentId);
        assertThat(resp.storageKey()).isEqualTo("k");
        verify(attachmentRepository).save(existing);
    }

    @Test
    void completeInitFile_attachmentNotFound_throwsException() {
        // given
        UUID userId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () ->
                service.completeInitFile(userId, new AttachmentCompleteRequest(attachmentId, null)));
    }

    @Test
    void completeInitFile_accessDenied_throwsException() {
        // given
        UUID userId = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        var existing = new Attachment();
        existing.setId(attachmentId);
        existing.setUploaderId(other);
        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(existing));

        //when / then
        assertThrows(BusinessException.class, () ->
                service.completeInitFile(userId, new AttachmentCompleteRequest(attachmentId, null)));
    }

    @Test
    void openMaterialById_publicVisibility_returnsPresignedUrl() {
        // given
        UUID materialId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setVisibility(Visibility.PUBLIC);
        Attachment attachment = new Attachment();
        attachment.setStorageKey("key");
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(attachmentRepository.findByMaterialId(materialId)).thenReturn(Optional.of(attachment));
        when(s3Service.presignGetUrl("key", Duration.ofMinutes(15))).thenReturn("https://get");

        //when
        String url = service.openMaterialById(materialId, userId, ActorType.STUDENT, false);

        //then
        assertThat(url).isEqualTo("https://get");
    }

    @Test
    void openMaterialById_nonPublic_nonAdmin_checksAuthoritiesAndReturnsUrl() {
        // given
        UUID materialId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setVisibility(Visibility.PRIVATE);
        material.setTutorId(UUID.randomUUID());
        Attachment attachment = new Attachment();
        attachment.setStorageKey("key");
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(attachmentRepository.findByMaterialId(materialId)).thenReturn(Optional.of(attachment));
        doNothing().when(service).checkAuthorities(material, userId, ActorType.TUTOR);
        when(s3Service.presignGetUrl("key", Duration.ofMinutes(15))).thenReturn("https://get");

        //then
        String url = service.openMaterialById(materialId, userId, ActorType.TUTOR, false);

        //then
        assertThat(url).isEqualTo("https://get");
        verify(service).checkAuthorities(material, userId, ActorType.TUTOR);
    }

    @Test
    void downloadMaterial_buildsResponseWithHeaders() {
        // given
        UUID materialId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Material material = new Material();
        material.setId(materialId);
        material.setVisibility(Visibility.PUBLIC);
        Attachment attachment = new Attachment();
        attachment.setStorageKey("k");
        attachment.setFilename("file name.txt");
        attachment.setContentType("text/plain");
        attachment.setSize(123L);
        when(materialRepository.findById(materialId)).thenReturn(Optional.of(material));
        when(attachmentRepository.findByMaterialId(materialId)).thenReturn(Optional.of(attachment));
        ResponseInputStream<GetObjectResponse> s3is = mock(ResponseInputStream.class);
        when(s3Client.getObject(any(GetObjectRequest.class))).thenReturn(s3is);

        //when
        DownloadMaterialResult result = service.downloadMaterial(materialId, userId, ActorType.STUDENT, false);

        //then
        HttpHeaders headers = result.headers();
        assertThat(headers.getContentLength()).isEqualTo(123L);
        assertThat(headers.getContentType()).isEqualTo(MediaType.parseMediaType("text/plain"));
        String encoded = URLEncoder.encode("file name.txt", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        assertThat(headers.getFirst(HttpHeaders.CONTENT_DISPOSITION)).contains(encoded);
        assertThat(result.body()).isNotNull();
        verify(s3Client).getObject(any(GetObjectRequest.class));
    }
}