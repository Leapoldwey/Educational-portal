package org.example.materialservice.dto.attachment;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record AttachmentInitRequest(@Size(max = 255, message = "filename must be 0-255 characters")
                                    String filename,
                                    @Size(max = 100, message = "contentType must be 0-100 characters")
                                    @JsonProperty("content_type")
                                    String contentType,
                                    Long size) {
}
