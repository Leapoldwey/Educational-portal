package org.example.aggregatelogserivce.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.aggregatelogserivce.dto.CentralAuditDto;
import org.example.aggregatelogserivce.entity.CentralAudit;
import org.example.aggregatelogserivce.exception.BusinessException;
import org.example.aggregatelogserivce.exception.ErrorCode;
import org.example.aggregatelogserivce.mapper.CentralAuditMapper;
import org.example.aggregatelogserivce.repository.CentralAuditRepository;
import org.example.aggregatelogserivce.service.CentralLogService;
import org.example.core.audit.SavingAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CentralLogServiceImpl implements CentralLogService {
    private final CentralAuditMapper centralAuditMapper;
    private final CentralAuditRepository centralAuditRepository;

    @Override
    @Transactional
    public CentralAuditDto saveLog(SavingAuditLog auditLog) {
        CentralAudit audit = centralAuditMapper.toEntity(auditLog);

        centralAuditRepository.save(audit);

        return centralAuditMapper.toDto(audit);
    }

    @Override
    @Transactional(readOnly = true)
    public CentralAuditDto findById(UUID id) {
        CentralAudit audit = centralAuditRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.CENTRAL_AUDIT_NOT_FOUND, id));

        return centralAuditMapper.toDto(audit);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CentralAuditDto> findAll(Pageable pageable) {
        return centralAuditRepository.findAll(pageable).map(centralAuditMapper::toDto);
    }
}
