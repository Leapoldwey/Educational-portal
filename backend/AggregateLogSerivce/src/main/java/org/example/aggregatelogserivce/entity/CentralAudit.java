package org.example.aggregatelogserivce.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "central_audit")
public class CentralAudit {
    @Id
    private UUID id;

    @Column(name = "audit_id")
    private UUID auditId;

    @Column(name = "actor_id")
    private UUID actorId;

    private String action;

    @Column(name = "entity_type")
    private String entityType;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    private boolean success;
}
