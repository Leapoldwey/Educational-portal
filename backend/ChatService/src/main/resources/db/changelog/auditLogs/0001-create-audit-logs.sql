--liquibase formatted sql

--changeset Mihail:0501-create-audit-logs
CREATE TABLE if not exists audit_logs
(
    id          uuid PRIMARY KEY,
    action      varchar(245) NOT NULL,
    entity_type varchar(245),
    details     jsonb,
    created_at  timestamp    NOT NULL DEFAULT now()
);

--changeset Mihail:0502-indexes-audit-logs
CREATE INDEX IF NOT EXISTS idx_audit_logs_created_at ON audit_logs (created_at);
CREATE INDEX IF NOT EXISTS idx_audit_logs_action ON audit_logs (action);
CREATE INDEX IF NOT EXISTS idx_audit_logs_entity_type ON audit_logs (entity_type);
