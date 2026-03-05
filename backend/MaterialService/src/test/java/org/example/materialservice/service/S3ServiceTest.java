package org.example.materialservice.service;

import org.example.materialservice.config.S3Properties;
import org.example.materialservice.dto.attachment.PresignedUpload;
import org.example.materialservice.exception.BusinessException;
import org.example.materialservice.repository.AttachmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.lang.reflect.Field;
import java.net.URI;
import java.net.URL;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class S3ServiceTest {
    @Mock
    private S3Client s3Client;
    @Mock
    private S3Presigner s3Presigner;
    @Mock
    private AttachmentRepository attachmentRepository;


    @InjectMocks
    private S3Service s3Service;

    private void setBucket(S3Service svc, String bucket) throws Exception {
        Field f = S3Service.class.getDeclaredField("bucket");
        f.setAccessible(true);
        f.set(svc, bucket);
    }

    @Test
    void presignPut_returnsPresignedUpload() throws Exception {
        // given
        setBucket(s3Service, "my-bucket");
        String key = "conv/key";
        String contentType = "image/png";
        Duration ttl = Duration.ofMinutes(15);
        URL expectedUrl = URI.create("https://test.url").toURL();
        PresignedPutObjectRequest presignedPut = mock(PresignedPutObjectRequest.class);
        when(presignedPut.url()).thenReturn(expectedUrl);
        when(s3Presigner.presignPutObject((PutObjectPresignRequest) any())).thenReturn(presignedPut);

        // when
        PresignedUpload res = s3Service.presignPut(key, contentType, ttl);

        // then
        assertThat(res).isNotNull();
        assertThat(res.url()).isEqualTo(expectedUrl.toString());
        assertThat(res.key()).isEqualTo(key);
    }

    @Test
    void headObject_emptyKey_throws() throws Exception {
        //given
        setBucket(s3Service, "bucket");

        //when / then
        assertThrows(BusinessException.class, () -> s3Service.headObject(""));
    }

    @Test
    void headObject_validKey_callsClient() throws Exception {
        //given
        setBucket(s3Service, "bucket");
        HeadObjectResponse resp = mock(HeadObjectResponse.class);
        when(s3Client.headObject((HeadObjectRequest) any())).thenReturn(resp);

        //when
        HeadObjectResponse got = s3Service.headObject("some/key");

        //then
        assertThat(got).isSameAs(resp);
        verify(s3Client).headObject((HeadObjectRequest) any());
    }

    @Test
    void presignGetUrl_returnsUrl() throws Exception {
        // given
        S3Properties s3Properties = mock(S3Properties.class);
        S3Client s3Client = mock(S3Client.class);
        when(s3Properties.getBucketName()).thenReturn("my-bucket");
        S3Service s3ServiceWithMocks = new S3Service(s3Client, s3Presigner, s3Properties, attachmentRepository);
        PresignedGetObjectRequest presignedGet = mock(PresignedGetObjectRequest.class);
        when(presignedGet.url()).thenReturn(URI.create("https://test").toURL());
        when(s3Presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(presignedGet);

        // when
        String url = s3ServiceWithMocks.presignGetUrl("some/key", Duration.ofMinutes(15));

        // then
        assertThat(url).isEqualTo("https://test");
    }
}