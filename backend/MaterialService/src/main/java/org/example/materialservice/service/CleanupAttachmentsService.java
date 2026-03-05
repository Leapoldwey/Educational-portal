package org.example.materialservice.service;

import lombok.RequiredArgsConstructor;
import org.example.materialservice.aop.Auditable;
import org.example.materialservice.repository.AttachmentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class CleanupAttachmentsService {
    private final AttachmentRepository attachmentRepository;

    @Value("${app.attachment.threshold-days:30}")
    private long threshold;

    @Transactional
    @Auditable(action = "CLEANUP_ATTACHMENT", entityType = "Attachment")
    public void cleanup() {
        Instant thresholdDate = Instant.now().minus(threshold, ChronoUnit.DAYS);
        attachmentRepository.deleteUnusedOlderThan(thresholdDate);
    }
}
