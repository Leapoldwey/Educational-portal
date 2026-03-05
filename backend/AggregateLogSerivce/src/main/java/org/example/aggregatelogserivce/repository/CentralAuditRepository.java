package org.example.aggregatelogserivce.repository;

import org.example.aggregatelogserivce.entity.CentralAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CentralAuditRepository extends JpaRepository<CentralAudit, UUID> {
}
