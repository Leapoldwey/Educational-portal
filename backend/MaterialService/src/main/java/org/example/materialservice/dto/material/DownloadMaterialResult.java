package org.example.materialservice.dto.material;

import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

public record DownloadMaterialResult(StreamingResponseBody body, HttpHeaders headers) {
}
