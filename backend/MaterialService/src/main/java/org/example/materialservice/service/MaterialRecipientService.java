package org.example.materialservice.service;

import org.example.materialservice.dto.recipient.CreatedMaterialRecipient;
import org.example.materialservice.dto.recipient.CreatingMaterialRecipient;
import org.example.materialservice.dto.recipient.MaterialRecipientDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface MaterialRecipientService {
    List<CreatedMaterialRecipient> addRecipient(UUID userId, CreatingMaterialRecipient dto);

    void removeRecipientById(UUID userId, UUID recipientId, UUID materialId);

    MaterialRecipientDto findById(UUID userId, UUID recipientRecordId);

    Page<MaterialRecipientDto> findByMaterialId(UUID userId, UUID materialId, Pageable pageable);

    void markSeen(UUID userId, UUID materialId);
}
