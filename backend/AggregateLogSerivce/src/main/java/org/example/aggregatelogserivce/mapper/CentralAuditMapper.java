package org.example.aggregatelogserivce.mapper;

import org.example.aggregatelogserivce.dto.CentralAuditDto;
import org.example.aggregatelogserivce.entity.CentralAudit;
import org.example.core.audit.SavingAuditLog;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CentralAuditMapper {
    CentralAudit toEntity(SavingAuditLog savingAuditLog);

    CentralAuditDto toDto(CentralAudit centralAudit);
}
