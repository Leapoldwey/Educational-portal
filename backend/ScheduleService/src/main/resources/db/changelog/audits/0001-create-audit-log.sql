--liquibase formatted sql

--changeset Mihail:0801-create-audit-log
CREATE TABLE audit_logs
(
    id          uuid PRIMARY KEY,
    action      varchar(255) NOT NULL,
    entity_type varchar(255),
    details     jsonb,
    created_at  timestamp
);

--changeset Mihail:0702-indexes-audit-log
CREATE INDEX IF NOT EXISTS idx_auditlog_created_at ON audit_logs (created_at);
CREATE INDEX IF NOT EXISTS idx_auditlog_entity_action_created ON audit_logs (entity_type, action, created_at);

