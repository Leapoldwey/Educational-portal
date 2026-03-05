package org.example.aggregatelogserivce.service;

import org.example.aggregatelogserivce.dto.CentralAuditDto;
import org.example.core.audit.SavingAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface CentralLogService {
    CentralAuditDto saveLog(SavingAuditLog auditLog);

    CentralAuditDto findById(UUID id);

    Page<CentralAuditDto> findAll(Pageable pageable);
}
