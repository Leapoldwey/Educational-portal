package org.example.studentservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "s3")
public class S3Properties {
    private String endpoint;
    private String accessKey;
    private String secretKey;
    private String bucketName;
    private String region;
    private Long maxFileSizeBytes = 5 * 1024 * 1024L;
    private List<String> allowedContentTypes = List.of("image/jpeg", "image/png", "image/webp");
    private Boolean publicRead = false;
}
