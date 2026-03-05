package org.example.studentservice.service.impl;

import org.example.studentservice.config.S3Properties;
import org.example.studentservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class S3StorageServiceImplTest {
    @Mock
    private S3Client s3Client;
    @Mock
    private S3Properties properties;

    @InjectMocks
    private S3StorageServiceImpl service;

    @Captor
    private ArgumentCaptor<PutObjectRequest> putRequestCaptor;
    @Captor
    private ArgumentCaptor<DeleteObjectRequest> deleteRequestCaptor;

    @Test
    void uploadPhoto_nullOrEmpty_returnsNull() {
        //given
        String result1 = service.uploadPhoto("photos", null);
        assertThat(result1).isNull();
        MultipartFile empty = mock(MultipartFile.class);
        when(empty.isEmpty()).thenReturn(true);

        //when
        String result2 = service.uploadPhoto("photos", empty);

        // then
        assertThat(result2).isNull();
        verifyNoInteractions(s3Client);
    }

    @Test
    void uploadPhoto_tooLarge_throwsBusinessException() {
        //given
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(10_000L);
        when(properties.getMaxFileSizeBytes()).thenReturn(1_000L);

        //when / then
        assertThrows(BusinessException.class, () -> service.uploadPhoto("photos", file));
        verifyNoInteractions(s3Client);
    }

    @Test
    void uploadPhoto_ioException_throwsBusinessException() throws IOException {
        //given
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(10L);
        when(properties.getMaxFileSizeBytes()).thenReturn(null);
        when(file.getOriginalFilename()).thenReturn("img.png");
        when(file.getInputStream()).thenThrow(new IOException("io fail"));

        //when / then
        assertThrows(BusinessException.class, () -> service.uploadPhoto("photos", file));
        verifyNoInteractions(s3Client);
    }

    @Test
    void uploadPhoto_s3ExceptionIsTranslated() throws IOException {
        //given
        byte[] bytes = "data".getBytes();
        MultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", bytes);
        when(properties.getBucketName()).thenReturn("bucket");
        when(properties.getMaxFileSizeBytes()).thenReturn(null);

        //when / then
        doThrow(S3Exception.builder().message("s3 fail").build())
                .when(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        assertThrows(BusinessException.class, () -> service.uploadPhoto("photos", file));
    }

    @Test
    void uploadPhoto_success_returnsKeyAndCallsS3() throws IOException {
        //given
        byte[] bytes = "content".getBytes();
        MultipartFile file = new MockMultipartFile("file", "picture.jpg", "image/jpeg", bytes);
        when(properties.getBucketName()).thenReturn("my-bucket");
        when(properties.getMaxFileSizeBytes()).thenReturn(null);

        //when
        String key = service.uploadPhoto("photos", file);

        //then
        verify(s3Client).putObject(putRequestCaptor.capture(), any(RequestBody.class));
        PutObjectRequest put = putRequestCaptor.getValue();
        assertThat(put.bucket()).isEqualTo("my-bucket");
        String expectedDate = LocalDate.now().format(DateTimeFormatter.ISO_DATE);
        assertThat(put.key()).startsWith("photos/" + expectedDate + "/");
        assertThat(key).isNotNull();
        assertThat(key).startsWith("photos/" + expectedDate + "/");
        assertThat(key).endsWith(".jpg");
    }

    @Test
    void deletePhoto_nullOrBlank_noCallToS3() {
        //when
        service.deletePhoto(null);
        service.deletePhoto("");
        service.deletePhoto("   ");

        //then
        verifyNoInteractions(s3Client);
    }

    @Test
    void deletePhoto_success_callsS3Delete() {
        //given
        when(properties.getBucketName()).thenReturn("bucket-name");
        String key = "photos/some-key.jpg";

        //when
        service.deletePhoto(key);

        //then
        verify(s3Client).deleteObject(deleteRequestCaptor.capture());
        DeleteObjectRequest req = deleteRequestCaptor.getValue();
        assertThat(req.bucket()).isEqualTo("bucket-name");
        assertThat(req.key()).isEqualTo(key);
    }

    @Test
    void deletePhoto_s3ExceptionTranslated() {
        //given
        when(properties.getBucketName()).thenReturn("b");
        String key = "k";

        //when / then
        doThrow(S3Exception.builder().message("nope").build())
                .when(s3Client).deleteObject(any(DeleteObjectRequest.class));
        assertThrows(BusinessException.class, () -> service.deletePhoto(key));
    }
}