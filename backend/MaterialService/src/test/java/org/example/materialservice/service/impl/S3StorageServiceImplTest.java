package org.example.materialservice.service.impl;

import org.example.materialservice.config.S3Properties;
import org.example.materialservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class S3StorageServiceImplTest {
    @Mock
    private S3Client s3Client;
    @Mock
    private S3Properties properties;

    @InjectMocks
    private S3StorageServiceImpl service;

    @Test
    void deleteFile_nullOrBlank_noCalls() {
        // when
        service.deleteFile(null);
        service.deleteFile("   ");

        // then
        verifyNoInteractions(s3Client);
    }

    @Test
    void deleteFile_s3Throws_throwsBusinessException() {
        // given
        String key = "some/key";
        when(properties.getBucketName()).thenReturn("bucket");
        doThrow(S3Exception.builder().message("fail").build()).when(s3Client).deleteObject(any(DeleteObjectRequest.class));

        // when / then
        assertThrows(BusinessException.class, () -> service.deleteFile(key));
    }

    @Test
    void deleteFile_success_callsS3() {
        // given
        String key = "some/key";
        when(properties.getBucketName()).thenReturn("bucket");

        // when
        service.deleteFile(key);

        // then
        verify(s3Client).deleteObject(argThat((DeleteObjectRequest dor) ->
                dor.bucket().equals("bucket") && dor.key().equals(key)
        ));
    }
}