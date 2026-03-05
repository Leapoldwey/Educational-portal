--liquibase formatted sql

--changeset Mihail:0101-create-central-audit
CREATE TABLE central_audit
(
    id         uuid PRIMARY KEY,
    audit_id   uuid not null,
    actorId    uuid not null,
    action     varchar(255),
    entityType varchar(255),
    createdAt  timestamp,
    success    boolean
);
