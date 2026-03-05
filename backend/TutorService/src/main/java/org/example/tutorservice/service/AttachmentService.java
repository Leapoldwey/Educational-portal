package org.example.tutorservice.service;


import org.example.tutorservice.dto.attachment.AttachmentCompleteRequest;
import org.example.tutorservice.dto.attachment.AttachmentCompleteResponse;
import org.example.tutorservice.dto.attachment.AttachmentInitRequest;
import org.example.tutorservice.dto.attachment.AttachmentInitResponse;
import org.example.tutorservice.dto.credential.DownloadMaterialResult;

import java.util.UUID;

public interface AttachmentService {
    AttachmentInitResponse initFile(UUID userId, AttachmentInitRequest request);

    AttachmentCompleteResponse completeInitFile(UUID userId, AttachmentCompleteRequest request);

    String openCredentialById(UUID credentialId);

    DownloadMaterialResult downloadMaterial(UUID credentialId);
}
