package org.example.materialservice.service;

import lombok.RequiredArgsConstructor;
import org.example.materialservice.aop.Auditable;
import org.example.materialservice.repository.AttachmentRepository;
import org.example.materialservice.repository.MaterialRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class CleanupMaterialService {
    private final MaterialRepository materialRepository;
    private final AttachmentRepository attachmentRepository;

    @Value("${app.meterial.threshold-days:30}")
    private long threshold;

    @Transactional
    @Auditable(action = "CLEANUP_MATERIAL", entityType = "Material")
    public void cleanup() {
        Instant thresholdDate = Instant.now().minus(threshold, ChronoUnit.DAYS);
        materialRepository.deleteOlderThan(thresholdDate);
        attachmentRepository.deleteOlderThan(thresholdDate);
    }
}
