package org.example.materialservice.service;

import org.example.materialservice.dto.attachment.AttachmentCompleteRequest;
import org.example.materialservice.dto.attachment.AttachmentCompleteResponse;
import org.example.materialservice.dto.attachment.AttachmentInitRequest;
import org.example.materialservice.dto.attachment.AttachmentInitResponse;
import org.example.materialservice.dto.material.DownloadMaterialResult;
import org.example.materialservice.enums.ActorType;

import java.util.UUID;

public interface AttachmentService {
    AttachmentInitResponse initFile(UUID userId, AttachmentInitRequest request);

    AttachmentCompleteResponse completeInitFile(UUID userId, AttachmentCompleteRequest request);

    String openMaterialById(UUID materialId, UUID userId, ActorType actorType, boolean isAdmin);

    DownloadMaterialResult downloadMaterial(UUID materialId, UUID userId, ActorType actorType, boolean isAdmin);
}
